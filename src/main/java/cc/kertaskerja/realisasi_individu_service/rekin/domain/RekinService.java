package cc.kertaskerja.realisasi_individu_service.rekin.domain;

import cc.kertaskerja.integration.penetapan.PenetapanRekinIndividuClient;
import cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu;
import cc.kertaskerja.realisasi.domain.JenisLaporan;
import cc.kertaskerja.realisasi.domain.JenisRealisasi;
import cc.kertaskerja.realisasi_opd_service.sasaran.domain.SasaranOpdService;
import cc.kertaskerja.realisasi_individu_service.rekin.web.FaktorPenghambatRekinRequest;
import cc.kertaskerja.realisasi_individu_service.rekin.web.FaktorPenunjangRekinRequest;
import cc.kertaskerja.realisasi_individu_service.rekin.web.LaporanRealisasiRekinIndividuResponse;
import cc.kertaskerja.realisasi_individu_service.rekin.web.PenetapanRekinIndividuResponse;
import cc.kertaskerja.realisasi_individu_service.rekin.web.RekinRequest;
import cc.kertaskerja.realisasi_individu_service.rekin.web.RekinResponse;
import cc.kertaskerja.realisasi_individu_service.rekin.web.KeteranganRekinRequest;
import cc.kertaskerja.integration.kepegawaian.PegawaiClient;
import cc.kertaskerja.integration.upload.UploadClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.codec.multipart.FilePart;

@Service
public class RekinService {
    private static final Logger log = LoggerFactory.getLogger(RekinService.class);
    private final RekinIndividuRepository repository;
    private final PenetapanRekinIndividuClient penetapanClient;
    private final PegawaiClient pegawaiClient;
    private final UploadClient uploadClient;
    private final SasaranOpdService sasaranOpdService;

    @Value("${file.upload-dir:uploads}")
    private String uploadDir;

    public RekinService(
            RekinIndividuRepository repository,
            PenetapanRekinIndividuClient penetapanClient,
            PegawaiClient pegawaiClient,
            UploadClient uploadClient,
            SasaranOpdService sasaranOpdService
    ) {
        this.repository = repository;
        this.penetapanClient = penetapanClient;
        this.pegawaiClient = pegawaiClient;
        this.uploadClient = uploadClient;
        this.sasaranOpdService = sasaranOpdService;
    }

    public Mono<RekinResponse> createRekin(RekinRequest req) {
        return upsert(req)
                .map(this::toResponse)
                .flatMap(response -> applyPenetapan(Mono.just(response), req))
                .flatMap(this::syncToSasaranOpd);
    }

    private Mono<RekinResponse> syncToSasaranOpd(RekinResponse response) {
        String kodeSasaranOpd = response.kodeSasaranOpd();
        if (kodeSasaranOpd == null || kodeSasaranOpd.isBlank() || sasaranOpdService == null) {
            return Mono.just(response);
        }
        Mono<cc.kertaskerja.realisasi_opd_service.sasaran.domain.SasaranOpd> syncMono = sasaranOpdService.syncRealisasiFromRekin(
                response.kodeOpd(),
                response.tahun(),
                response.bulan(),
                kodeSasaranOpd,
                response.kodeIndikatorPkRekin(),
                response.kodeTargetPkRekin(),
                response.realisasi()
        );
        if (syncMono == null) {
            return Mono.just(response);
        }
        return syncMono
                .thenReturn(response)
                .onErrorResume(e -> {
                    log.warn("Gagal sinkronisasi realisasi ke Sasaran OPD untuk kodeSasaranOpd={}: {}",
                            kodeSasaranOpd, e.getMessage());
                    return Mono.just(response);
                });
    }

    private Mono<RekinIndividu> upsert(RekinRequest req) {
        JenisRealisasi jenisRealisasi = req.jenisRealisasi();
        String bukti = req.buktiPendukung() != null ? req.buktiPendukung() : "";
        return repository
                .findFirstByKodeOpdAndNipAndTahunAndBulanAndLevelPegawaiAndKodePkRekinAndKodeIndikatorPkRekinAndKodeTargetPkRekin(
                        req.kodeOpd(), req.nip(), req.tahun(), req.bulan(), req.levelPegawai(),
                        req.kodePkRekin(), req.kodeIndikatorPKrekin(), req.kodeTargetPKrekin())
                .flatMap(existing -> {
                    String kodeSasaranOpd = req.kodeSasaranOpd() != null && !req.kodeSasaranOpd().isBlank()
                            ? req.kodeSasaranOpd()
                            : existing.kodeSasaranOpd();
                    RekinIndividu updated = new RekinIndividu(
                            existing.id(),
                            existing.kodeOpd(), existing.nip(), existing.tahun(), existing.bulan(), existing.levelPegawai(),
                            existing.kodePkRekin(), existing.kodeIndikatorPkRekin(), existing.kodeTargetPkRekin(),
                            kodeSasaranOpd,
                            req.realisasi(), jenisRealisasi,
                            existing.faktorPenunjang(), existing.faktorPenghambat(),
                            bukti != null && !bukti.isBlank() ? bukti : existing.buktiPendukung(),
                            req.keteranganBuktiPendukung() != null ? req.keteranganBuktiPendukung() : existing.keteranganBuktiPendukung(),
                            req.keterangan() != null ? req.keterangan() : existing.keterangan(),
                            existing.createdBy(), existing.lastModifiedBy(),
                            existing.createdDate(), existing.lastModifiedDate()
                    );
                    return repository.save(updated);
                })
                .switchIfEmpty(Mono.defer(() -> {
                    RekinIndividu newEntity = RekinIndividu.of(
                            req.kodeOpd(), req.nip(), req.tahun(), req.bulan(), req.levelPegawai(),
                            req.kodePkRekin(), req.kodeIndikatorPKrekin(), req.kodeTargetPKrekin(),
                            req.kodeSasaranOpd(),
                            req.realisasi(), jenisRealisasi,
                            "", "", bukti, req.keteranganBuktiPendukung(), req.keterangan());
                    return repository.save(newEntity);
                }));
    }

    private RekinResponse toResponse(RekinIndividu entity) {
        return RekinResponse.from(entity, null, null, null);
    }

    private Mono<RekinResponse> applyPenetapan(Mono<RekinResponse> responseMono, RekinRequest req) {
        Mono<PenetapanRekinIndividu.RekinIndividuData> penetapanData =
                penetapanClient.fetchRekinIndividu(req.nip(), req.kodeOpd(), Integer.parseInt(req.tahun()), req.levelPegawai());

        return responseMono.flatMap(response -> penetapanData
                .map(data -> enrichWithPenetapan(response, data))
                .switchIfEmpty(Mono.just(response))
        ).onErrorResume(e -> {
            log.warn("Gagal menghubungi penetapan untuk nip={}, kodeOpd={}, tahun={}: {}",
                    req.nip(), req.kodeOpd(), req.tahun(), e.getMessage());
            return responseMono;
        });
    }

    private RekinResponse enrichWithPenetapan(
            RekinResponse response,
            PenetapanRekinIndividu.RekinIndividuData data
    ) {
        if (data.rekins() == null) {
            return response;
        }
        PenetapanRekinIndividu.RekinData matchingRekin = data.rekins().stream()
                .filter(r -> r.kodePk().equals(response.kodePkRekin()))
                .findFirst()
                .orElse(null);
        if (matchingRekin == null) {
            return response;
        }
        PenetapanRekinIndividu.IndikatorRekinData matchingIndikator = matchingRekin.indikatorPk().stream()
                .filter(i -> i.kodeIndikatorPk().equals(response.kodeIndikatorPkRekin()))
                .findFirst()
                .orElse(null);
        if (matchingIndikator == null) {
            return response;
        }
        PenetapanRekinIndividu.TargetRekinData matchingTarget = matchingIndikator.targetPk().stream()
                .filter(t -> t.kodeTargetPk().equals(response.kodeTargetPkRekin()))
                .findFirst()
                .orElse(null);
        if (matchingTarget == null) {
            return response;
        }
        Double realisasiValue = response.realisasi() != null
                ? response.realisasi().doubleValue() : null;
        var capaianResult = RekinIndividu.hitungCapaian(realisasiValue, matchingTarget.target());
        String kodeSasaranOpd = response.kodeSasaranOpd() != null && !response.kodeSasaranOpd().isBlank()
                ? response.kodeSasaranOpd()
                : matchingRekin.kodeSasaranOpd();
        return new RekinResponse(
                response.id(), response.kodeOpd(), response.nip(),
                response.tahun(), response.levelPegawai(), response.bulan(),
                response.kodePkRekin(), response.kodeIndikatorPkRekin(), response.kodeTargetPkRekin(),
                kodeSasaranOpd,
                response.realisasi(), response.jenisRealisasi(),
                response.faktorPenunjang(), response.faktorPenghambat(), response.buktiPendukung(),
                response.createdBy(), response.lastModifiedBy(),
                response.createdDate(), response.lastModifiedDate(),
                matchingTarget.target(), capaianResult.capaian(), capaianResult.keteranganCapaian(), response.keteranganBuktiPendukung(), response.keterangan()
        );
    }

    public Mono<RekinIndividu> updateFaktorPenunjang(FaktorPenunjangRekinRequest req) {
        return repository
                .findFirstByKodeOpdAndNipAndTahunAndBulanAndLevelPegawaiAndKodePkRekinAndKodeIndikatorPkRekinAndKodeTargetPkRekin(
                        req.kodeOpd(), req.nip(), req.tahun(), req.bulan(), req.levelPegawai(),
                        req.kodePkRekin(), req.kodeIndikator(), req.kodeTarget())
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Data realisasi tidak ditemukan")))
                .flatMap(existing -> {
                    RekinIndividu updated = new RekinIndividu(
                            existing.id(),
                            existing.kodeOpd(), existing.nip(), existing.tahun(), existing.bulan(), existing.levelPegawai(),
                            existing.kodePkRekin(), existing.kodeIndikatorPkRekin(), existing.kodeTargetPkRekin(),
                            existing.kodeSasaranOpd(),
                            existing.realisasi(), existing.jenisRealisasi(),
                            req.faktorPenunjang(),
                            existing.faktorPenghambat(), existing.buktiPendukung(), existing.keteranganBuktiPendukung(), existing.keterangan(),
                            existing.createdBy(), existing.lastModifiedBy(),
                            existing.createdDate(), existing.lastModifiedDate()
                    );
                    return repository.save(updated);
                });
    }

    public Mono<RekinIndividu> updateFaktorPenghambat(FaktorPenghambatRekinRequest req) {
        return repository
                .findFirstByKodeOpdAndNipAndTahunAndBulanAndLevelPegawaiAndKodePkRekinAndKodeIndikatorPkRekinAndKodeTargetPkRekin(
                        req.kodeOpd(), req.nip(), req.tahun(), req.bulan(), req.levelPegawai(),
                        req.kodePkRekin(), req.kodeIndikator(), req.kodeTarget())
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Data realisasi tidak ditemukan")))
                .flatMap(existing -> {
                    RekinIndividu updated = new RekinIndividu(
                            existing.id(),
                            existing.kodeOpd(), existing.nip(), existing.tahun(), existing.bulan(), existing.levelPegawai(),
                            existing.kodePkRekin(), existing.kodeIndikatorPkRekin(), existing.kodeTargetPkRekin(),
                            existing.kodeSasaranOpd(),
                            existing.realisasi(), existing.jenisRealisasi(),
                            existing.faktorPenunjang(),
                            req.faktorPenghambat(), existing.buktiPendukung(), existing.keteranganBuktiPendukung(), existing.keterangan(),
                            existing.createdBy(), existing.lastModifiedBy(),
                            existing.createdDate(), existing.lastModifiedDate()
                    );
                    return repository.save(updated);
                 });
    }

    public Mono<RekinIndividu> updateKeterangan(KeteranganRekinRequest req) {
        return repository
                .findFirstByKodeOpdAndNipAndTahunAndBulanAndLevelPegawaiAndKodePkRekinAndKodeIndikatorPkRekinAndKodeTargetPkRekin(
                        req.kodeOpd(), req.nip(), req.tahun(), req.bulan(), req.levelPegawai(),
                        req.kodePkRekin(), req.kodeIndikatorPKrekin(), req.kodeTargetPKrekin())
                .switchIfEmpty(Mono.defer(() -> repository.save(RekinIndividu.of(
                        req.kodeOpd(), req.nip(), req.tahun(), req.bulan(), req.levelPegawai(),
                        req.kodePkRekin(), req.kodeIndikatorPKrekin(), req.kodeTargetPKrekin(),
                         null, null, null, "", "", "", "", req.keterangan()))))
                .flatMap(existing -> repository.save(existing.withKeterangan(req.keterangan())));
    }

    public reactor.core.publisher.Flux<RekinResponse> getAllByKodeOpdAndTahunAndBulanAndLevelPegawai(String kodeOpd, String tahun, String bulan, String levelPegawai) {
        return repository.findAllByKodeOpdAndTahunAndBulanAndLevelPegawai(kodeOpd, tahun, bulan, levelPegawai)
                .collectList()
                .flatMapMany(list -> {
                    Map<String, List<RekinIndividu>> byNip = list.stream().collect(Collectors.groupingBy(RekinIndividu::nip));
                    return reactor.core.publisher.Flux.fromIterable(byNip.entrySet())
                            .flatMap(entry -> {
                                String nip = entry.getKey();
                                List<RekinIndividu> rekins = entry.getValue();
                                return penetapanClient.fetchRekinIndividu(nip, kodeOpd, Integer.parseInt(tahun), levelPegawai)
                                        .map(penetapanData -> {
                                            return rekins.stream().map(rekin -> {
                                                Double target = null;
                                                Double capaian = null;
                                                String ket = null;

                                                if (penetapanData.rekins() != null) {
                                                    for (var r : penetapanData.rekins()) {
                                                        if (r.kodePk().equals(rekin.kodePkRekin()) && r.indikatorPk() != null) {
                                                            for (var ind : r.indikatorPk()) {
                                                                if (ind.kodeIndikatorPk().equals(rekin.kodeIndikatorPkRekin()) && ind.targetPk() != null) {
                                                                    for (var t : ind.targetPk()) {
                                                                        if (t.kodeTargetPk().equals(rekin.kodeTargetPkRekin())) {
                                                                            target = t.target();
                                                                            break;
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                                if (target != null) {
                                                    Double realisasiValue = rekin.realisasi() != null ? rekin.realisasi().doubleValue() : null;
                                                    var capaianResult = RekinIndividu.hitungCapaian(realisasiValue, target);
                                                    capaian = capaianResult.capaian();
                                                    ket = capaianResult.keteranganCapaian();
                                                }

                                                return RekinResponse.from(rekin, target, capaian, ket);
                                            }).toList();
                                        })
                                        .defaultIfEmpty(rekins.stream().map(rekin -> RekinResponse.from(rekin, null, null, null)).toList());
                            })
                            .flatMapIterable(Function.identity());
                });
    }

    // --- Laporan ---

    public reactor.core.publisher.Flux<LaporanRealisasiRekinIndividuResponse> getLaporanRealisasi(
            String nip, String kodeOpd, String tahun, String levelPegawai, JenisLaporan jenisLaporan, String bulan) {

        Mono<cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu.RekinIndividuData> penetapanMono =
                penetapanClient.fetchRekinIndividu(nip, kodeOpd, Integer.parseInt(tahun), levelPegawai)
                .onErrorResume(e -> Mono.empty());

        return Mono.zip(repository.findAllByKodeOpdAndNipAndTahun(kodeOpd, nip, tahun).collectList(), penetapanMono.defaultIfEmpty(new cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu.RekinIndividuData(null, null, null, null, null, List.of())))
                .flatMapMany(tuple -> {
                    List<RekinIndividu> list = tuple.getT1();
                    cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu.RekinIndividuData penetapanData = tuple.getT2();

                    Map<String, List<RekinIndividu>> grouped = list.stream()
                            .collect(Collectors.groupingBy(t -> t.kodeIndikatorPkRekin() + "|" + t.kodeTargetPkRekin()));

                    return reactor.core.publisher.Flux.fromIterable(grouped.values()).map(groupList -> {
                        RekinIndividu first = groupList.get(0);

                        String rekin = first.kodeIndikatorPkRekin();
                        String indikatorName = first.kodeIndikatorPkRekin();
                        String targetName = first.kodeTargetPkRekin();

                        if (penetapanData.rekins() != null) {
                            for (var r : penetapanData.rekins()) {
                                if (r.indikatorPk() != null) {
                                    for (var ind : r.indikatorPk()) {
                                        if (ind.kodeIndikatorPk().equals(first.kodeIndikatorPkRekin())) {
                                            if (r.rekin() != null) {
                                                rekin = r.rekin();
                                            }
                                            indikatorName = ind.namaIndikatorPk();
                                            if (ind.targetPk() != null) {
                                                for (var tgt : ind.targetPk()) {
                                                    if (tgt.kodeTargetPk().equals(first.kodeTargetPkRekin())) {
                                                        targetName = tgt.target() != null ? String.valueOf(tgt.target()) : first.kodeTargetPkRekin();
                                                        break;
                                                    }
                                                }
                                            }
                                            break;
                                        }
                                    }
                                }
                            }
                        }

                        Map<String, Double> listData = switch (jenisLaporan) {
                            case BULANAN -> {
                                if (bulan == null || bulan.isBlank()) {
                                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Parameter bulan wajib diisi untuk laporan BULANAN");
                                }
                                double total = groupList.stream()
                                        .filter(t -> bulan.equals(t.bulan()))
                                        .filter(t -> t.realisasi() != null)
                                        .mapToDouble(t -> t.realisasi().doubleValue())
                                        .sum();
                                yield Map.of(bulan, total);
                            }
                            case TRIWULAN -> hitungTriwulanKumulatif(groupList);
                            case TAHUNAN -> hitungBulanKumulatif(groupList);
                        };

                        Double totalRealisasi = null;
                        if (jenisLaporan == JenisLaporan.TRIWULAN || jenisLaporan == JenisLaporan.TAHUNAN) {
                            totalRealisasi = listData.values().stream()
                                    .mapToDouble(Double::doubleValue)
                                    .sum();
                        }

                        return new LaporanRealisasiRekinIndividuResponse(tahun, kodeOpd, nip, rekin, indikatorName, targetName, jenisLaporan, listData, totalRealisasi);
                    });
                });
    }

    public reactor.core.publisher.Flux<LaporanRealisasiRekinIndividuResponse> getLaporanRealisasiByOpd(
            String kodeOpd, String tahun, String levelPegawai, JenisLaporan jenisLaporan, String bulan, String levelRole, String nip) {

        List<String> validRoles = List.of("LEVEL_1", "LEVEL_2", "LEVEL_3", "LEVEL_4");
        if (!validRoles.contains(levelRole.toUpperCase())) {
            return reactor.core.publisher.Flux.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "levelRole tidak valid"));
        }

        return pegawaiClient.findPegawaiByNip(nip)
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Pegawai dengan NIP tersebut tidak ditemukan di service Kepegawaian")))
                .flatMapMany(pegawai -> {
                    Mono<cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu.RekinIndividuData> penetapanMono =
                            penetapanClient.fetchRekinIndividu(nip, kodeOpd, Integer.parseInt(tahun), levelRole)
                            .onErrorResume(e -> Mono.empty());

                    return Mono.zip(repository.findAllByKodeOpdAndNipAndTahun(kodeOpd, nip, tahun).collectList(),
                                    penetapanMono.defaultIfEmpty(new cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu.RekinIndividuData(null, null, null, null, null, List.of())))
                            .flatMapMany(tuple -> {
                                List<RekinIndividu> list = tuple.getT1();
                                cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu.RekinIndividuData penetapanData = tuple.getT2();

                                Map<String, List<RekinIndividu>> grouped = list.stream()
                                        .collect(Collectors.groupingBy(t -> t.nip() + "|" + t.kodeIndikatorPkRekin() + "|" + t.kodeTargetPkRekin()));

                                return reactor.core.publisher.Flux.fromIterable(grouped.values()).map(groupList -> {
                                    RekinIndividu first = groupList.get(0);

                                    String rekin = first.kodeIndikatorPkRekin();
                                    String indikatorName = first.kodeIndikatorPkRekin();
                                    String targetName = first.kodeTargetPkRekin();

                                    if (penetapanData.rekins() != null) {
                                        for (var r : penetapanData.rekins()) {
                                            if (r.indikatorPk() != null) {
                                                for (var ind : r.indikatorPk()) {
                                                    if (ind.kodeIndikatorPk().equals(first.kodeIndikatorPkRekin())) {
                                                        if (r.rekin() != null) {
                                                            rekin = r.rekin();
                                                        }
                                                        indikatorName = ind.namaIndikatorPk();
                                                        if (ind.targetPk() != null) {
                                                            for (var tgt : ind.targetPk()) {
                                                                if (tgt.kodeTargetPk().equals(first.kodeTargetPkRekin())) {
                                                                    targetName = tgt.target() != null ? String.valueOf(tgt.target()) : first.kodeTargetPkRekin();
                                                                    break;
                                                                }
                                                            }
                                                        }
                                                        break;
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Map<String, Double> listData = switch (jenisLaporan) {
                                        case BULANAN -> {
                                            if (bulan == null || bulan.isBlank()) {
                                                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Parameter bulan wajib diisi untuk laporan BULANAN");
                                            }
                                            double total = groupList.stream()
                                                    .filter(t -> bulan.equals(t.bulan()))
                                                    .filter(t -> t.realisasi() != null)
                                                    .mapToDouble(t -> t.realisasi().doubleValue())
                                                    .sum();
                                            yield Map.of(bulan, total);
                                        }
                                        case TRIWULAN -> hitungTriwulanKumulatif(groupList);
                                        case TAHUNAN -> hitungBulanKumulatif(groupList);
                                    };

                                    Double totalRealisasi = null;
                                    if (jenisLaporan == JenisLaporan.TRIWULAN || jenisLaporan == JenisLaporan.TAHUNAN) {
                                        totalRealisasi = listData.values().stream()
                                                .mapToDouble(Double::doubleValue)
                                                .sum();
                                    }

                                    return new LaporanRealisasiRekinIndividuResponse(tahun, kodeOpd, first.nip(), rekin, indikatorName, targetName, jenisLaporan, listData, totalRealisasi);
                                });
                            });
                });
    }

    private Map<String, Double> hitungTriwulanKumulatif(List<RekinIndividu> groupList) {
        Map<String, Double> triwulanMap = new TreeMap<>();
        for (int triwulan = 1; triwulan <= 4; triwulan++) {
            int awalBulan = (triwulan - 1) * 3 + 1;
            int akhirBulan = triwulan * 3;
            boolean adaData = groupList.stream()
                    .filter(t -> t.realisasi() != null)
                    .anyMatch(t -> {
                        int b = Integer.parseInt(t.bulan());
                        return b >= awalBulan && b <= akhirBulan;
                    });
            if (adaData) {
                double kumulatif = groupList.stream()
                        .filter(t -> t.realisasi() != null)
                        .filter(t -> Integer.parseInt(t.bulan()) <= akhirBulan)
                        .mapToDouble(t -> t.realisasi().doubleValue())
                        .sum();
                triwulanMap.put(String.valueOf(triwulan), kumulatif);
            }
        }
        return triwulanMap;
    }

    private Map<String, Double> hitungBulanKumulatif(List<RekinIndividu> groupList) {
        TreeMap<Integer, Double> bulanMap = new TreeMap<>();
        for (RekinIndividu t : groupList) {
            if (t.realisasi() == null) continue;
            int noBulan = Integer.parseInt(t.bulan());
            bulanMap.merge(noBulan, t.realisasi().doubleValue(), Double::sum);
        }
        Map<String, Double> result = new TreeMap<>();
        for (var entry : bulanMap.entrySet()) {
            result.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        return result;
    }

    public Mono<PenetapanRekinIndividuResponse> searchRekin(String kodeOpd, String tahun, String levelPegawai, String bulan, String levelRole, String nip) {
        List<String> validRoles = List.of("LEVEL_1", "LEVEL_2", "LEVEL_3", "LEVEL_4");
        if (!validRoles.contains(levelRole.toUpperCase())) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "levelRole tidak valid"));
        }

        int tahunInt = Integer.parseInt(tahun);

        return pegawaiClient.findPegawaiByNip(nip)
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Pegawai dengan NIP tersebut tidak ditemukan di service Kepegawaian")))
                .flatMap(pegawai -> getPenetapanByNip(nip, kodeOpd, tahunInt, levelPegawai, bulan))
                .onErrorResume(e -> {
                    log.warn("Gagal menghubungi penetapan saat search rekin nip={}, kodeOpd={}, tahun={}, levelPegawai={}: {}",
                            nip, kodeOpd, tahun, levelPegawai, e.getMessage());
                    return Mono.just(new PenetapanRekinIndividuResponse(
                            nip, null, kodeOpd, tahunInt, levelPegawai, parseInteger(bulan), List.of()
                    ));
                });
    }

    // --- Penetapan Integration ---
    public Mono<PenetapanRekinIndividuResponse> getPenetapanByNip(String nip, String kodeOpd, int tahun, String levelPegawai, String bulan) {
        return penetapanClient.fetchRekinIndividu(nip, kodeOpd, tahun, levelPegawai)
                .flatMap(data -> {
                    if (bulan == null || bulan.isBlank()) {
                        return Mono.just(toResponseWithoutBulan(data));
                    }
                    return buildResponseWithBulanAndLevelPegawai(data, nip, kodeOpd, tahun, bulan, levelPegawai);
                });
    }

    private PenetapanRekinIndividuResponse toResponseWithoutBulan(PenetapanRekinIndividu.RekinIndividuData data) {
        List<PenetapanRekinIndividuResponse.RekinPenetapanResponse> rekins = data.rekins().stream()
                .map(this::mapRekinToResponse)
                .toList();
        return new PenetapanRekinIndividuResponse(
                data.pegawaiId(), data.nama(), data.kodeOpd(), data.tahunAktif(), null, null, rekins
        );
    }

    private PenetapanRekinIndividuResponse.RekinPenetapanResponse mapRekinToResponse(
            PenetapanRekinIndividu.RekinData rekin
    ) {
        List<PenetapanRekinIndividuResponse.IndikatorPenetapanResponse> indikators = rekin.indikatorPk().stream()
                .map(this::mapIndikatorToResponse)
                .toList();
        List<PenetapanRekinIndividuResponse.RenaksiPenetapanResponse> renaksis = rekin.renaksis().stream()
                .map(r -> {
                    List<PenetapanRekinIndividuResponse.PelaksanaanPenetapanResponse> pelaksanaans = r.pelaksanaans().stream()
                            .map(p -> new PenetapanRekinIndividuResponse.PelaksanaanPenetapanResponse(p.id(), p.kodePelaksanaan(), p.bulanPelaksanaan(), p.bobotPelaksanaan(), null, null, null, null, null, null, null, null))
                            .toList();
                    return new PenetapanRekinIndividuResponse.RenaksiPenetapanResponse(
                            r.id(), r.urutanRenaksi(), r.kodeRenaksi(), r.namaRenaksi(), r.anggaranRenaksi(), pelaksanaans
                    );
                })
                .toList();
        return new PenetapanRekinIndividuResponse.RekinPenetapanResponse(
                rekin.id(), rekin.kodeSasaranOpd(), rekin.kodePk(), rekin.rekin(), rekin.anggaranPk(), rekin.versi(), indikators, renaksis
        );
    }

    private PenetapanRekinIndividuResponse.IndikatorPenetapanResponse mapIndikatorToResponse(
            PenetapanRekinIndividu.IndikatorRekinData indikator
    ) {
        List<PenetapanRekinIndividuResponse.TargetPenetapanResponse> targets = indikator.targetPk().stream()
                .map(t -> new PenetapanRekinIndividuResponse.TargetPenetapanResponse(
                        t.id(), t.kodeTargetPk(), t.tahun(), t.target(), t.satuan(),
                        null, null, null, null, null, null, null, null, null
                ))
                .toList();
        return new PenetapanRekinIndividuResponse.IndikatorPenetapanResponse(
                indikator.id(), indikator.kodeIndikatorPk(), indikator.namaIndikatorPk(), targets
        );
    }

    private Mono<PenetapanRekinIndividuResponse> buildResponseWithBulanAndLevelPegawai(
            PenetapanRekinIndividu.RekinIndividuData data,
            String nip, String kodeOpd, int tahun, String bulan, String levelPegawai
    ) {
        String tahunStr = String.valueOf(tahun);
        return repository.findAllByKodeOpdAndNipAndTahunAndBulanAndLevelPegawai(kodeOpd, nip, tahunStr, bulan, levelPegawai)
                .collectList()
                .map(localList -> {
                    Map<String, RekinIndividu> localTargetMap = buildLocalTargetMap(localList);
                    List<PenetapanRekinIndividuResponse.RekinPenetapanResponse> rekins = data.rekins().stream()
                            .map(r -> mergeRekinWithRealisasi(r, localTargetMap))
                            .toList();
                    return new PenetapanRekinIndividuResponse(
                            data.pegawaiId(), data.nama(), data.kodeOpd(), data.tahunAktif(), data.levelPegawai(),
                            parseInteger(bulan), rekins
                    );
                });
    }

    private Map<String, RekinIndividu> buildLocalTargetMap(List<RekinIndividu> localList) {
        return localList.stream()
                .collect(Collectors.toMap(
                        r -> buildTargetKey(r.kodePkRekin(), r.kodeIndikatorPkRekin(), r.kodeTargetPkRekin()),
                        Function.identity()
                ));
    }

    private String buildTargetKey(String kodePkRekin, String kodeIndikatorPkRekin, String kodeTargetPkRekin) {
        return kodePkRekin + "|" + kodeIndikatorPkRekin + "|" + kodeTargetPkRekin;
    }

    private PenetapanRekinIndividuResponse.RekinPenetapanResponse mergeRekinWithRealisasi(
            PenetapanRekinIndividu.RekinData rekin,
            Map<String, RekinIndividu> localTargetMap
    ) {
        List<PenetapanRekinIndividuResponse.IndikatorPenetapanResponse> indikators = rekin.indikatorPk().stream()
                .map(ind -> mergeIndikatorWithRealisasi(rekin.kodePk(), ind, localTargetMap))
                .toList();
        List<PenetapanRekinIndividuResponse.RenaksiPenetapanResponse> renaksis = rekin.renaksis().stream()
                .map(r -> {
                    List<PenetapanRekinIndividuResponse.PelaksanaanPenetapanResponse> pelaksanaans = r.pelaksanaans().stream()
                            .map(p -> new PenetapanRekinIndividuResponse.PelaksanaanPenetapanResponse(p.id(), p.kodePelaksanaan(), p.bulanPelaksanaan(), p.bobotPelaksanaan(), null, null, null, null, null, null, null, null))
                            .toList();
                    return new PenetapanRekinIndividuResponse.RenaksiPenetapanResponse(
                            r.id(), r.urutanRenaksi(), r.kodeRenaksi(), r.namaRenaksi(), r.anggaranRenaksi(), pelaksanaans
                    );
                })
                .toList();
        return new PenetapanRekinIndividuResponse.RekinPenetapanResponse(
                rekin.id(), rekin.kodeSasaranOpd(), rekin.kodePk(), rekin.rekin(),
                rekin.anggaranPk(), rekin.versi(), indikators, renaksis
        );
    }

    private PenetapanRekinIndividuResponse.IndikatorPenetapanResponse mergeIndikatorWithRealisasi(
            String kodePk,
            PenetapanRekinIndividu.IndikatorRekinData indikator,
            Map<String, RekinIndividu> localTargetMap
    ) {
        List<PenetapanRekinIndividuResponse.TargetPenetapanResponse> targets = indikator.targetPk().stream()
                .map(t -> mergeTargetWithRealisasi(kodePk, indikator.kodeIndikatorPk(), t, localTargetMap))
                .toList();
        return new PenetapanRekinIndividuResponse.IndikatorPenetapanResponse(
                indikator.id(), indikator.kodeIndikatorPk(), indikator.namaIndikatorPk(), targets
        );
    }

    private PenetapanRekinIndividuResponse.TargetPenetapanResponse mergeTargetWithRealisasi(
            String kodePk, String kodeIndikatorPk,
            PenetapanRekinIndividu.TargetRekinData target,
            Map<String, RekinIndividu> localTargetMap
    ) {
        String key = buildTargetKey(kodePk, kodeIndikatorPk, target.kodeTargetPk());
        RekinIndividu local = localTargetMap.get(key);
        Double realisasiValue = local != null && local.realisasi() != null
                ? local.realisasi().doubleValue() : null;
        RekinIndividu.CapaianResult capaianResult = RekinIndividu.hitungCapaian(realisasiValue, target.target());
        String faktorPenunjang = local != null ? local.faktorPenunjang() : null;
        String faktorPenghambat = local != null ? local.faktorPenghambat() : null;
        String buktiPendukung = local != null ? local.buktiPendukung() : null;
        String keteranganBuktiPendukung = local != null ? local.keteranganBuktiPendukung() : null;
        String keterangan = local != null ? local.keterangan() : null;
        String jenisRealisasi = local != null && local.jenisRealisasi() != null ? local.jenisRealisasi().name() : null;
        return new PenetapanRekinIndividuResponse.TargetPenetapanResponse(
                target.id(), target.kodeTargetPk(), target.tahun(), target.target(), target.satuan(),
                realisasiValue, capaianResult.capaian(), capaianResult.keteranganCapaian(),
                faktorPenunjang, faktorPenghambat, buktiPendukung, keteranganBuktiPendukung, keterangan, jenisRealisasi
        );
    }

    private Integer parseInteger(String value) {
        return value == null ? null : Integer.parseInt(value);
    }

    public Mono<String> uploadFile(FilePart file) {
        return uploadClient.uploadFile(file)
                .map(UploadClient.UploadMetadata::url);
    }
}
