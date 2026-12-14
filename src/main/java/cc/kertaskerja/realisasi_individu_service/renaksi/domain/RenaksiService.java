package cc.kertaskerja.realisasi_individu_service.renaksi.domain;

import cc.kertaskerja.realisasi.domain.JenisLaporan;
import cc.kertaskerja.realisasi_individu_service.renaksi.web.FaktorPenghambatRenaksiRequest;
import cc.kertaskerja.realisasi_individu_service.renaksi.web.FaktorPenunjangRenaksiRequest;
import cc.kertaskerja.realisasi_individu_service.renaksi.web.KeteranganRenaksiRequest;
import cc.kertaskerja.realisasi_individu_service.renaksi.web.LaporanRealisasiRenaksiIndividuResponse;
import cc.kertaskerja.realisasi_individu_service.renaksi.web.RenaksiIndividuRequest;
import cc.kertaskerja.realisasi_individu_service.renaksi.web.RenaksiResponse;
import cc.kertaskerja.realisasi_individu_service.rekin.web.PenetapanRekinIndividuResponse;
import cc.kertaskerja.integration.upload.UploadClient;
import cc.kertaskerja.integration.kepegawaian.PegawaiClient;
import cc.kertaskerja.integration.penetapan.PenetapanRenaksiOpdClient;
import cc.kertaskerja.integration.penetapan.PenetapanRekinIndividuClient;
import cc.kertaskerja.realisasi_opd_service.renaksi.domain.RenaksiOpdService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.codec.multipart.FilePart;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

@Service
public class RenaksiService {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(RenaksiService.class);
    private final RenaksiIndividuRepository renaksiIndividuRepository;
    private final UploadClient uploadClient;
    private final PegawaiClient pegawaiClient;
    private final PenetapanRekinIndividuClient penetapanClient;
    private final PenetapanRenaksiOpdClient penetapanRenaksiOpdClient;
    private final RenaksiOpdService renaksiOpdService;

    @Value("${file.upload-dir:uploads}")
    private String uploadDir;

    public RenaksiService(RenaksiIndividuRepository renaksiIndividuRepository, UploadClient uploadClient, PegawaiClient pegawaiClient, PenetapanRekinIndividuClient penetapanClient, PenetapanRenaksiOpdClient penetapanRenaksiOpdClient, RenaksiOpdService renaksiOpdService) {
        this.renaksiIndividuRepository = renaksiIndividuRepository;
        this.uploadClient = uploadClient;
        this.pegawaiClient = pegawaiClient;
        this.penetapanClient = penetapanClient;
        this.penetapanRenaksiOpdClient = penetapanRenaksiOpdClient;
        this.renaksiOpdService = renaksiOpdService;
    }

    public Mono<RenaksiResponse> submitRealisasiTarget(RenaksiIndividuRequest req) {
        return penetapanClient.fetchRekinIndividu(req.nip(), req.kodeOpd(), Integer.parseInt(req.tahun()), req.levelPegawai())
                // Penetapan bisa mengembalikan body kosong; jangan sampai realisasi individu tidak tersimpan.
                .defaultIfEmpty(new cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu.RekinIndividuData(
                        req.nip(), null, req.kodeOpd(), Integer.parseInt(req.tahun()), req.levelPegawai(), List.of()))
                .flatMap(penetapanData -> {
                    return saveRealisasiTarget(req)
                            .map(response -> enrichWithPenetapan(response, penetapanData));
                })
                .onErrorResume(e -> {
                    log.warn("Gagal menghubungi penetapan untuk nip={}, kodeOpd={}, tahun={}: {}",
                            req.nip(), req.kodeOpd(), req.tahun(), e.getMessage());
                    return saveRealisasiTarget(req)
                            .map(r -> RenaksiResponse.from(r, null, null, null));
                })
                .flatMap(response -> syncToRenaksiOpd(response, req));
    }

    private Mono<RenaksiResponse> syncToRenaksiOpd(RenaksiResponse response, RenaksiIndividuRequest req) {
        if (renaksiOpdService == null || req.bulan() == null || req.bulan().isBlank()) {
            return Mono.just(response);
        }

        return penetapanRenaksiOpdClient.fetchRenaksiOpd(req.kodeOpd(), Integer.parseInt(req.tahun()))
                .onErrorResume(e -> {
                    log.warn("Gagal mengambil penetapan renaksi OPD untuk kodeOpd={}, tahun={}: {}",
                            req.kodeOpd(), req.tahun(), e.getMessage());
                    return Mono.empty();
                })
                .flatMap(root -> {
                    cc.kertaskerja.integration.penetapan.renaksi.PenetapanRenaksiOpd.RenaksiPenetapanData matching =
                            findPenetapanRenaksiOpd(root, req.kodeRekin(), req.nip());
                    if (matching == null) {
                        log.warn("Penetapan renaksi OPD tidak ditemukan untuk kodePk={}, nip={}, kodeOpd={}, tahun={}",
                                req.kodeRekin(), req.nip(), req.kodeOpd(), req.tahun());
                        return Mono.just(response);
                    }
                    return sumRealisasiIndividu(req)
                            .flatMap(total -> renaksiOpdService.syncRealisasiFromRenaksiIndividu(
                                    req.kodeOpd(), req.tahun(), req.bulan(),
                                    matching.kodeRencanaAksiOpd(), total))
                            .thenReturn(response)
                            .onErrorResume(e -> {
                                log.warn("Gagal sinkronisasi realisasi renaksi individu ke Renaksi OPD untuk kodePk={}: {}",
                                        req.kodeRekin(), e.getMessage());
                                return Mono.just(response);
                            });
                })
                .switchIfEmpty(Mono.just(response));
    }

    private cc.kertaskerja.integration.penetapan.renaksi.PenetapanRenaksiOpd.RenaksiPenetapanData findPenetapanRenaksiOpd(
            cc.kertaskerja.integration.penetapan.renaksi.PenetapanRenaksiOpd.PenetapanRenaksiOpdRoot root,
            String kodeRekin,
            String nip
    ) {
        if (root == null || root.renaksiOpds() == null) {
            return null;
        }
        return root.renaksiOpds().stream()
                .filter(item -> Objects.equals(item.kodePk(), kodeRekin)
                        && Objects.equals(item.pegawaiId(), nip))
                .findFirst()
                .orElse(null);
    }

    private Mono<BigDecimal> sumRealisasiIndividu(RenaksiIndividuRequest req) {
        return renaksiIndividuRepository
                .findAllByKodeOpdAndNipAndKodeRekinAndTahunAndLevelPegawaiAndBulan(
                        req.kodeOpd(), req.nip(), req.kodeRekin(), req.tahun(), req.levelPegawai(), req.bulan())
                .map(item -> item.realisasi() == null ? BigDecimal.ZERO : item.realisasi())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Mono<RenaksiIndividu> saveRealisasiTarget(RenaksiIndividuRequest req) {
        return renaksiIndividuRepository
                .findFirstByKodeOpdAndNipAndKodeRekinAndKodeRenaksiAndKodePelaksanaanAndTahunAndLevelPegawaiAndBulan(
                        req.kodeOpd(), req.nip(), req.kodeRekin(),
                        req.kodeRenaksi(), req.kodePelaksanaan(),
                        req.tahun(), req.levelPegawai(), req.bulan())
                .flatMap(existing -> renaksiIndividuRepository.save(buildUpdatedRealisasiTarget(existing, req)))
                .switchIfEmpty(Mono.defer(() -> renaksiIndividuRepository.save(buildUncheckedRealisasiTarget(req))));
    }

    private RenaksiResponse enrichWithPenetapan(
            RenaksiIndividu response,
            cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu.RekinIndividuData data
    ) {
        log.info("enrichWithPenetapan called for req: rekin={}, renaksi={}, pel={}", response.kodeRekin(), response.kodeRenaksi(), response.kodePelaksanaan());
        if (data.rekins() == null || data.rekins().isEmpty()) {
            log.warn("enrichWithPenetapan: data.rekins() is null or empty");
            return RenaksiResponse.from(response, null, null, null);
        }
        cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu.RekinData matchingRekin = data.rekins().stream()
                .filter(r -> r.kodePk().equals(response.kodeRekin()))
                .findFirst()
                .orElse(null);
        if (matchingRekin == null) {
            log.warn("enrichWithPenetapan: matchingRekin not found for {}", response.kodeRekin());
            return RenaksiResponse.from(response, null, null, null);
        }
        cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu.RenaksiRekinData matchingRenaksi = matchingRekin.renaksis().stream()
                .filter(r -> r.kodeRenaksi().equals(response.kodeRenaksi()))
                .findFirst()
                .orElse(null);
        if (matchingRenaksi == null) {
            log.warn("enrichWithPenetapan: matchingRenaksi not found for {}", response.kodeRenaksi());
            return RenaksiResponse.from(response, null, null, null);
        }
        cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu.PelaksanaanRekinData matchingPelaksanaan = matchingRenaksi.pelaksanaans().stream()
                .filter(p -> p.kodePelaksanaan().equals(response.kodePelaksanaan()))
                .findFirst()
                .orElse(null);
        if (matchingPelaksanaan == null) {
            log.warn("enrichWithPenetapan: matchingPelaksanaan not found for {}", response.kodePelaksanaan());
            return RenaksiResponse.from(response, null, null, null);
        }
        Double realisasiValue = response.realisasi() != null
                ? response.realisasi().doubleValue() : null;
        Double bobotValue = matchingPelaksanaan.bobotPelaksanaan() != null
                ? matchingPelaksanaan.bobotPelaksanaan().doubleValue() : null;
        if (matchingPelaksanaan.bulanPelaksanaan() != null
                && response.bulan() != null
                && !matchingPelaksanaan.bulanPelaksanaan().toString().equals(response.bulan().trim())) {
            log.warn("Bulan realisasi ({}) berbeda dengan bulan pelaksanaan penetapan ({}) untuk kodePelaksanaan={}. "
                            + "Nilai akan tersimpan pada bulan yang dikirim.",
                    response.bulan(), matchingPelaksanaan.bulanPelaksanaan(), response.kodePelaksanaan());
        }
        log.info("enrichWithPenetapan: found bobotValue={}", bobotValue);
        var capaianResult = RenaksiIndividu.hitungCapaian(realisasiValue, bobotValue);
        return RenaksiResponse.from(
                response, bobotValue, capaianResult.capaian(), capaianResult.keteranganCapaian()
        );
    }

    public Flux<RenaksiIndividu> getAllByNipAndKodeOpdAndTahunAndBulanLevelPegawai(String nip, String kodeOpd, String tahun, String levelPegawai, String bulan) {
        return renaksiIndividuRepository.findAllByKodeOpdAndNipAndTahunAndLevelPegawaiAndBulan(kodeOpd, nip, tahun, levelPegawai, bulan);
    }

    public Mono<PenetapanRekinIndividuResponse> searchRealisasi(String kodeOpd, String tahun, String levelPegawai, String bulan, String levelRole, String nip) {
        java.util.List<String> validRoles = java.util.List.of("LEVEL_1", "LEVEL_2", "LEVEL_3", "LEVEL_4");
        if (!validRoles.contains(levelRole.toUpperCase())) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "levelRole tidak valid"));
        }

        int tahunInt = Integer.parseInt(tahun);

        return pegawaiClient.findPegawaiByNip(nip)
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Pegawai dengan NIP tersebut tidak ditemukan di service Kepegawaian")))
                .flatMap(pegawai -> getPenetapanByNip(nip, kodeOpd, tahunInt, bulan, levelPegawai))
                .onErrorResume(e -> {
                    log.warn("Gagal menghubungi penetapan saat search realisasi nip={}, kodeOpd={}, tahun={}, levelPegawai={} : {}",
                            nip, kodeOpd, tahun, e.getMessage());
                    return Mono.just(new PenetapanRekinIndividuResponse(
                            nip, null, kodeOpd, tahunInt, levelPegawai, parseInteger(bulan), List.of()
                    ));
                });
    }

    public Flux<LaporanRealisasiRenaksiIndividuResponse> getLaporanRealisasi(
            String nip, String kodeOpd, String tahun, String levelPegawai, JenisLaporan jenisLaporan, String bulan) {
        Mono<cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu.RekinIndividuData> penetapanMono =
                penetapanClient.fetchRekinIndividu(nip, kodeOpd, Integer.parseInt(tahun), levelPegawai)
                        .onErrorResume(e -> Mono.empty());

        return Mono.zip(
                        renaksiIndividuRepository.findAllByKodeOpdAndNipAndTahun(kodeOpd, nip, tahun).collectList(),
                        penetapanMono.defaultIfEmpty(new cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu.RekinIndividuData(null, null, null, null, null, List.of())))
                .flatMapMany(tuple -> {
                    List<RenaksiIndividu> list = tuple.getT1();
                    cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu.RekinIndividuData penetapanData = tuple.getT2();

                    Map<String, List<RenaksiIndividu>> grouped = list.stream()
                            .collect(java.util.stream.Collectors.groupingBy(t -> t.kodeRenaksi() + "|" + t.kodePelaksanaan()));

                    return Flux.fromIterable(grouped.values()).map(groupList -> {
                        RenaksiIndividu first = groupList.get(0);

                        String namaRenaksi = findNamaRenaksi(penetapanData, first.kodeRekin(), first.kodeRenaksi());
                        String bobotPelaksanaan = findBobotPelaksanaan(penetapanData, first.kodeRekin(), first.kodeRenaksi(), first.kodePelaksanaan());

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
                            totalRealisasi = listData.entrySet().stream()
                                    .max(java.util.Map.Entry.comparingByKey())
                                    .map(java.util.Map.Entry::getValue)
                                    .orElse(0.0);
                        }

                        return new LaporanRealisasiRenaksiIndividuResponse(tahun, levelPegawai, kodeOpd, nip,
                                namaRenaksi != null ? namaRenaksi : first.kodeRenaksi(), bobotPelaksanaan, jenisLaporan, listData, totalRealisasi);
                    });
                });
    }

    public Flux<LaporanRealisasiRenaksiIndividuResponse> getLaporanRealisasiByOpd(
            String kodeOpd, String tahun, String levelPegawai, JenisLaporan jenisLaporan, String bulan, String levelRole, String nip) {
        java.util.List<String> validRoles = java.util.List.of("LEVEL_1", "LEVEL_2", "LEVEL_3", "LEVEL_4");
        if (!validRoles.contains(levelRole.toUpperCase())) {
            return Flux.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "levelRole tidak valid"));
        }

        return pegawaiClient.findPegawaiByNip(nip)
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Pegawai dengan NIP tersebut tidak ditemukan di service Kepegawaian")))
                .flatMapMany(pegawai -> {
                    Mono<cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu.RekinIndividuData> penetapanMono =
                            penetapanClient.fetchRekinIndividu(nip, kodeOpd, Integer.parseInt(tahun), levelPegawai)
                                    .onErrorResume(e -> Mono.empty());

                    return Mono.zip(
                                    renaksiIndividuRepository.findAllByKodeOpdAndNipAndTahun(kodeOpd, nip, tahun).collectList(),
                                    penetapanMono.defaultIfEmpty(new cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu.RekinIndividuData(null, null, null, null, null, List.of())))
                            .flatMapMany(tuple -> {
                                List<RenaksiIndividu> list = tuple.getT1();
                                cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu.RekinIndividuData penetapanData = tuple.getT2();

                                Map<String, List<RenaksiIndividu>> grouped = list.stream()
                                        .collect(java.util.stream.Collectors.groupingBy(t -> t.nip() + "|" + t.kodeRenaksi() + "|" + t.kodePelaksanaan()));

                                return Flux.fromIterable(grouped.values()).map(groupList -> {
                                    RenaksiIndividu first = groupList.get(0);

                                    String namaRenaksi = findNamaRenaksi(penetapanData, first.kodeRekin(), first.kodeRenaksi());
                                    String bobotPelaksanaan = findBobotPelaksanaan(penetapanData, first.kodeRekin(), first.kodeRenaksi(), first.kodePelaksanaan());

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
                                        totalRealisasi = listData.entrySet().stream()
                                                .max(java.util.Map.Entry.comparingByKey())
                                                .map(java.util.Map.Entry::getValue)
                                                .orElse(0.0);
                                    }

                                    return new LaporanRealisasiRenaksiIndividuResponse(tahun, levelPegawai, kodeOpd, first.nip(),
                                            namaRenaksi != null ? namaRenaksi : first.kodeRenaksi(), bobotPelaksanaan, jenisLaporan, listData, totalRealisasi);
                                });
                            });
                });
    }

    private String findNamaRenaksi(
            cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu.RekinIndividuData data,
            String kodeRekin, String kodeRenaksi) {
        if (data.rekins() == null) {
            return null;
        }
        for (cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu.RekinData rekin : data.rekins()) {
            if (!kodeRekin.equals(rekin.kodePk())) {
                continue;
            }
            if (rekin.renaksis() == null) {
                continue;
            }
            for (cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu.RenaksiRekinData renaksi : rekin.renaksis()) {
                if (kodeRenaksi.equals(renaksi.kodeRenaksi())) {
                    return renaksi.namaRenaksi();
                }
            }
        }
        return null;
    }

    private String findBobotPelaksanaan(
            cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu.RekinIndividuData data,
            String kodeRekin, String kodeRenaksi, String kodePelaksanaan) {
        if (data.rekins() == null) {
            return null;
        }
        for (cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu.RekinData rekin : data.rekins()) {
            if (!kodeRekin.equals(rekin.kodePk())) {
                continue;
            }
            if (rekin.renaksis() == null) {
                continue;
            }
            for (cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu.RenaksiRekinData renaksi : rekin.renaksis()) {
                if (!kodeRenaksi.equals(renaksi.kodeRenaksi())) {
                    continue;
                }
                if (renaksi.pelaksanaans() == null) {
                    continue;
                }
                for (cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu.PelaksanaanRekinData pelaksanaan : renaksi.pelaksanaans()) {
                    if (kodePelaksanaan.equals(pelaksanaan.kodePelaksanaan())) {
                        return pelaksanaan.bobotPelaksanaan() != null ? String.valueOf(pelaksanaan.bobotPelaksanaan()) : null;
                    }
                }
            }
        }
        return null;
    }

    private Map<String, Double> hitungTriwulanKumulatif(List<RenaksiIndividu> groupList) {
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

    private Map<String, Double> hitungBulanKumulatif(List<RenaksiIndividu> groupList) {
        TreeMap<Integer, Double> bulanMap = new TreeMap<>();
        for (RenaksiIndividu t : groupList) {
            if (t.realisasi() == null) continue;
            int noBulan = Integer.parseInt(t.bulan());
            bulanMap.merge(noBulan, t.realisasi().doubleValue(), Double::sum);
        }
        double akumulasi = 0.0;
        Map<String, Double> result = new TreeMap<>();
        for (var entry : bulanMap.entrySet()) {
            akumulasi += entry.getValue();
            result.put(String.valueOf(entry.getKey()), akumulasi);
        }
        return result;
    }

    public Mono<RenaksiIndividu> updateFaktorPenunjang(FaktorPenunjangRenaksiRequest req) {
        return renaksiIndividuRepository
                .findFirstByKodeOpdAndNipAndKodeRekinAndKodeRenaksiAndKodePelaksanaanAndTahunAndLevelPegawaiAndBulan(
                        req.kodeOpd(), req.nip(), req.kodeRekin(),
                        req.kodeRenaksi(), req.kodePelaksanaan(),
                        req.tahun(), req.levelPegawai(), req.bulan())
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Data realisasi tidak ditemukan")))
                .flatMap(existing -> {
                    RenaksiIndividu updated = new RenaksiIndividu(
                            existing.id(),
                            existing.kodeOpd(), existing.nip(),
                            existing.kodeRekin(),
                            existing.kodeRenaksi(),
                            existing.kodePelaksanaan(),
                            existing.realisasi(),
                            existing.tahun(), existing.bulan(), existing.levelPegawai(), existing.satuan(), existing.status(),
                            existing.jenisRealisasi(),
                            req.faktorPenunjang(), existing.faktorPenghambat(), existing.buktiPendukung(), existing.keteranganBuktiPendukung(), existing.keterangan(),
                            existing.createdBy(), existing.lastModifiedBy(),
                            existing.createdDate(), existing.lastModifiedDate()
                    );
                    return renaksiIndividuRepository.save(updated);
                });
    }

    public Mono<RenaksiIndividu> updateFaktorPenghambat(FaktorPenghambatRenaksiRequest req) {
        return renaksiIndividuRepository
                .findFirstByKodeOpdAndNipAndKodeRekinAndKodeRenaksiAndKodePelaksanaanAndTahunAndLevelPegawaiAndBulan(
                        req.kodeOpd(), req.nip(), req.kodeRekin(),
                        req.kodeRenaksi(), req.kodePelaksanaan(),
                        req.tahun(), req.levelPegawai(), req.bulan())
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Data realisasi tidak ditemukan")))
                .flatMap(existing -> {
                    RenaksiIndividu updated = new RenaksiIndividu(
                            existing.id(),
                            existing.kodeOpd(), existing.nip(),
                            existing.kodeRekin(),
                            existing.kodeRenaksi(),
                            existing.kodePelaksanaan(),
                            existing.realisasi(),
                            existing.tahun(), existing.bulan(), existing.levelPegawai(), existing.satuan(), existing.status(),
                            existing.jenisRealisasi(),
                            existing.faktorPenunjang(), req.faktorPenghambat(), existing.buktiPendukung(), existing.keteranganBuktiPendukung(), existing.keterangan(),
                            existing.createdBy(), existing.lastModifiedBy(),
                            existing.createdDate(), existing.lastModifiedDate()
                    );
                    return renaksiIndividuRepository.save(updated);
                 });
    }

    public Mono<RenaksiIndividu> updateKeterangan(KeteranganRenaksiRequest req) {
        return renaksiIndividuRepository
                .findFirstByKodeOpdAndNipAndKodeRekinAndKodeRenaksiAndKodePelaksanaanAndTahunAndLevelPegawaiAndBulan(
                        req.kodeOpd(), req.nip(), req.kodeRekin(),
                        req.kodeRenaksi(), req.kodePelaksanaan(),
                        req.tahun(), req.levelPegawai(), req.bulan())
                .switchIfEmpty(Mono.defer(() -> renaksiIndividuRepository.save(RenaksiIndividu.of(
                        req.kodeOpd(), req.nip(), req.kodeRekin(), req.kodeRenaksi(), req.kodePelaksanaan(),
                        null, req.tahun(), req.bulan(), req.levelPegawai(), "", RenaksiStatus.UNCHECKED,
                        null, "", "", null, null, req.keterangan()))))
                .flatMap(existing -> renaksiIndividuRepository.save(existing.withKeterangan(req.keterangan())));
    }

    private static RenaksiIndividu buildUpdatedRealisasiTarget(RenaksiIndividu existing, RenaksiIndividuRequest req) {
        return new RenaksiIndividu(
                existing.id(),
                req.kodeOpd(), req.nip(),
                req.kodeRekin(),
                req.kodeRenaksi(),
                req.kodePelaksanaan(),
                req.realisasi(),
                req.tahun(), req.bulan(), req.levelPegawai(), req.satuan(), RenaksiStatus.UNCHECKED,
                req.jenisRealisasi(),
                existing.faktorPenunjang(), existing.faktorPenghambat(),
                req.buktiPendukung() != null && !req.buktiPendukung().isBlank() ? req.buktiPendukung() : existing.buktiPendukung(),
                req.keteranganBuktiPendukung() != null ? req.keteranganBuktiPendukung() : existing.keteranganBuktiPendukung(),
                req.keterangan() != null ? req.keterangan() : existing.keterangan(),
                existing.createdBy(), existing.lastModifiedBy(),
                existing.createdDate(), existing.lastModifiedDate()
        );
    }

    private static RenaksiIndividu buildUncheckedRealisasiTarget(RenaksiIndividuRequest req) {
        return RenaksiIndividu.of(
                req.kodeOpd(), req.nip(),
                req.kodeRekin(),
                req.kodeRenaksi(),
                req.kodePelaksanaan(),
                req.realisasi(),
                req.tahun(), req.bulan(), req.levelPegawai(), req.satuan(), RenaksiStatus.UNCHECKED,
                req.jenisRealisasi(), "", "", req.buktiPendukung(), req.keteranganBuktiPendukung(), req.keterangan()
        );
    }

    public Mono<cc.kertaskerja.realisasi_individu_service.rekin.web.PenetapanRekinIndividuResponse> getPenetapanByNip(String nip, String kodeOpd, int tahun, String bulan, String levelPegawai) {
        return penetapanClient.fetchRekinIndividu(nip, kodeOpd, tahun, levelPegawai)
                .flatMap(data -> buildResponseWithBulanAndLevelPegawai(data, nip, kodeOpd, tahun, bulan, levelPegawai));
    }

    private cc.kertaskerja.realisasi_individu_service.rekin.web.PenetapanRekinIndividuResponse.IndikatorPenetapanResponse mapIndikatorToResponse(
            cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu.IndikatorRekinData indikator
    ) {
        List<cc.kertaskerja.realisasi_individu_service.rekin.web.PenetapanRekinIndividuResponse.TargetPenetapanResponse> targets = indikator.targetPk().stream()
                .map(t -> new cc.kertaskerja.realisasi_individu_service.rekin.web.PenetapanRekinIndividuResponse.TargetPenetapanResponse(
                        t.id(), t.kodeTargetPk(), t.tahun(), t.target(), t.satuan(),
                        null, null, null, null, null, null, null, null, null
                ))
                .toList();
        return new cc.kertaskerja.realisasi_individu_service.rekin.web.PenetapanRekinIndividuResponse.IndikatorPenetapanResponse(
                indikator.id(), indikator.kodeIndikatorPk(), indikator.namaIndikatorPk(), targets
        );
    }

    private Mono<cc.kertaskerja.realisasi_individu_service.rekin.web.PenetapanRekinIndividuResponse> buildResponseWithBulanAndLevelPegawai(
            cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu.RekinIndividuData data,
            String nip, String kodeOpd, int tahun, String bulan, String levelPegawai
    ) {
        String tahunStr = String.valueOf(tahun);
        Flux<RenaksiIndividu> realisasiFlux;
        if (bulan == null || bulan.isBlank()) {
            realisasiFlux = renaksiIndividuRepository.findAllByKodeOpdAndNipAndTahun(kodeOpd, nip, tahunStr);
        } else {
            realisasiFlux = renaksiIndividuRepository.findAllByKodeOpdAndNipAndTahunAndLevelPegawaiAndBulan(kodeOpd, nip, tahunStr, levelPegawai, bulan);
        }

        return realisasiFlux
                .collectList()
                .map(localList -> {
                    Map<String, RenaksiIndividu> localTargetMap = buildLocalTargetMap(localList);
                    Integer bulanInt = (bulan != null && !bulan.isBlank()) ? Integer.parseInt(bulan) : null;
                    List<cc.kertaskerja.realisasi_individu_service.rekin.web.PenetapanRekinIndividuResponse.RekinPenetapanResponse> rekins;
                    if (bulanInt != null) {
                        rekins = data.rekins().stream()
                                .map(r -> mergeRekinWithRealisasi(r, localTargetMap, bulan))
                                .filter(r -> !r.renaksis().isEmpty())
                                .toList();
                    } else {
                        rekins = List.of();
                    }
                    return new cc.kertaskerja.realisasi_individu_service.rekin.web.PenetapanRekinIndividuResponse(
                            data.pegawaiId(), data.nama(), data.kodeOpd(), data.tahunAktif(), null, null, rekins
                    );
                });
    }

    private Map<String, RenaksiIndividu> buildLocalTargetMap(List<RenaksiIndividu> localList) {
        return localList.stream()
                .collect(java.util.stream.Collectors.toMap(
                        r -> buildTargetKey(r.kodeRekin(), r.kodeRenaksi(), r.kodePelaksanaan()),
                        java.util.function.Function.identity(),
                        (existing, replacement) -> existing
                ));
    }

    private String buildTargetKey(String kodeRekin, String kodeRenaksi, String kodePelaksanaan) {
        return kodeRekin + "|" + kodeRenaksi + "|" + kodePelaksanaan;
    }

    private cc.kertaskerja.realisasi_individu_service.rekin.web.PenetapanRekinIndividuResponse.RekinPenetapanResponse mergeRekinWithRealisasi(
            cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu.RekinData rekin,
            Map<String, RenaksiIndividu> localTargetMap,
            String bulan
    ) {
        Integer bulanInt = (bulan != null && !bulan.isBlank()) ? Integer.parseInt(bulan) : null;
        List<cc.kertaskerja.realisasi_individu_service.rekin.web.PenetapanRekinIndividuResponse.IndikatorPenetapanResponse> indikators = rekin.indikatorPk().stream()
                .map(this::mapIndikatorToResponse)
                .toList();
        List<cc.kertaskerja.realisasi_individu_service.rekin.web.PenetapanRekinIndividuResponse.RenaksiPenetapanResponse> renaksis = rekin.renaksis().stream()
                .map(r -> {
                    List<cc.kertaskerja.realisasi_individu_service.rekin.web.PenetapanRekinIndividuResponse.PelaksanaanPenetapanResponse> pelaksanaans = r.pelaksanaans().stream()
                            .filter(p -> bulanInt == null || p.bulanPelaksanaan() == null || p.bulanPelaksanaan().equals(bulanInt))
                            .map(p -> mergePelaksanaanWithRealisasi(rekin.kodePk(), r.kodeRenaksi(), p, localTargetMap))
                            .toList();
                    return new cc.kertaskerja.realisasi_individu_service.rekin.web.PenetapanRekinIndividuResponse.RenaksiPenetapanResponse(
                            r.id(), r.urutanRenaksi(), r.kodeRenaksi(), r.namaRenaksi(), r.anggaranRenaksi(), pelaksanaans
                    );
                })
                .filter(r -> bulanInt == null || !r.pelaksanaans().isEmpty())
                .sorted(java.util.Comparator.comparing(r -> r.urutanRenaksi() != null ? r.urutanRenaksi() : Integer.MAX_VALUE))
                .toList();
        return new cc.kertaskerja.realisasi_individu_service.rekin.web.PenetapanRekinIndividuResponse.RekinPenetapanResponse(
                rekin.id(), rekin.kodeSasaranOpd(), rekin.kodePk(), rekin.rekin(),
                rekin.anggaranPk(), rekin.versi(), indikators, renaksis
        );
    }

    private cc.kertaskerja.realisasi_individu_service.rekin.web.PenetapanRekinIndividuResponse.PelaksanaanPenetapanResponse mergePelaksanaanWithRealisasi(
            String kodeRekin, String kodeRenaksi,
            cc.kertaskerja.integration.penetapan.rekin.PenetapanRekinIndividu.PelaksanaanRekinData pelaksanaan,
            Map<String, RenaksiIndividu> localTargetMap
    ) {
        String key = buildTargetKey(kodeRekin, kodeRenaksi, pelaksanaan.kodePelaksanaan());
        RenaksiIndividu local = localTargetMap.get(key);
        Double realisasiValue = local != null && local.realisasi() != null
                ? local.realisasi().doubleValue() : null;
        Double bobotValue = pelaksanaan.bobotPelaksanaan() != null ? pelaksanaan.bobotPelaksanaan().doubleValue() : null;
        RenaksiIndividu.CapaianResult capaianResult = RenaksiIndividu.hitungCapaian(realisasiValue, bobotValue);
        String faktorPenunjang = local != null ? local.faktorPenunjang() : null;
        String faktorPenghambat = local != null ? local.faktorPenghambat() : null;
        String buktiPendukung = local != null ? local.buktiPendukung() : null;
        String keteranganBuktiPendukung = local != null ? local.keteranganBuktiPendukung() : null;
        String keterangan = local != null ? local.keterangan() : null;
        String jenisRealisasi = local != null && local.jenisRealisasi() != null ? local.jenisRealisasi().name() : null;
        return new cc.kertaskerja.realisasi_individu_service.rekin.web.PenetapanRekinIndividuResponse.PelaksanaanPenetapanResponse(
                pelaksanaan.id(), pelaksanaan.kodePelaksanaan(), pelaksanaan.bulanPelaksanaan(), pelaksanaan.bobotPelaksanaan(),
                realisasiValue, capaianResult.capaian(), capaianResult.keteranganCapaian(),
                faktorPenunjang, faktorPenghambat, buktiPendukung, keteranganBuktiPendukung, keterangan, jenisRealisasi
        );
    }

    public Mono<String> uploadFile(FilePart file) {
        return uploadClient.uploadFile(file)
                .map(UploadClient.UploadMetadata::url);
    }

    private Integer parseInteger(String value) {
        return value == null ? null : Integer.parseInt(value);
    }

}

