package cc.kertaskerja.realisasi_individu_service.renja.domain;

import cc.kertaskerja.realisasi.domain.JenisLaporan;
import cc.kertaskerja.realisasi_individu_service.renja.domain.kegiatan.RenjaKegiatanIndividu;
import cc.kertaskerja.realisasi_individu_service.renja.domain.kegiatan.RenjaKegiatanIndividuRepository;
import cc.kertaskerja.realisasi_individu_service.renja.domain.program.RenjaProgramIndividu;
import cc.kertaskerja.realisasi_individu_service.renja.domain.program.RenjaProgramIndividuRepository;
import cc.kertaskerja.realisasi_individu_service.renja.domain.subkegiatan.RenjaSubKegiatanIndividu;
import cc.kertaskerja.realisasi_individu_service.renja.domain.subkegiatan.RenjaSubKegiatanIndividuRepository;
import cc.kertaskerja.realisasi_individu_service.renja.web.kegiatan.LaporanRealisasiRenjaKegiatanIndividuResponse;
import cc.kertaskerja.realisasi_individu_service.renja.web.kegiatan.FaktorPenghambatTargetRenjaKegiatanRequest;
import cc.kertaskerja.realisasi_individu_service.renja.web.kegiatan.FaktorPenunjangTargetRenjaKegiatanRequest;
import cc.kertaskerja.realisasi_individu_service.renja.web.kegiatan.RenjaIndividuKegiatanRequest;
import cc.kertaskerja.realisasi_individu_service.renja.web.kegiatan.RenjaIndividuKegiatanResponse;
import cc.kertaskerja.realisasi_individu_service.renja.web.program.FaktorPenghambatTargetRenjaProgramRequest;
import cc.kertaskerja.realisasi_individu_service.renja.web.program.FaktorPenunjangTargetRenjaProgramRequest;
import cc.kertaskerja.realisasi_individu_service.renja.web.program.LaporanRealisasiRenjaProgramIndividuResponse;
import cc.kertaskerja.realisasi_individu_service.renja.web.program.RenjaIndividuProgramRequest;
import cc.kertaskerja.realisasi_individu_service.renja.web.program.RenjaIndividuProgramResponse;
import cc.kertaskerja.realisasi_individu_service.renja.web.subkegiatan.FaktorPenghambatTargetRenjaSubKegiatanRequest;
import cc.kertaskerja.realisasi_individu_service.renja.web.subkegiatan.FaktorPenunjangTargetRenjaSubKegiatanRequest;
import cc.kertaskerja.realisasi_individu_service.renja.web.program.KeteranganTargetRenjaProgramRequest;
import cc.kertaskerja.realisasi_individu_service.renja.web.kegiatan.KeteranganTargetRenjaKegiatanRequest;
import cc.kertaskerja.realisasi_individu_service.renja.web.subkegiatan.KeteranganTargetRenjaSubKegiatanRequest;
import cc.kertaskerja.realisasi_individu_service.renja.web.subkegiatan.LaporanRealisasiRenjaSubKegiatanIndividuResponse;
import cc.kertaskerja.realisasi_individu_service.renja.web.subkegiatan.RenjaIndividuSubKegiatanRequest;
import cc.kertaskerja.realisasi_individu_service.renja.web.subkegiatan.RenjaIndividuSubKegiatanResponse;
import cc.kertaskerja.realisasi_opd_service.renja.domain.RenjaOpdService;
import cc.kertaskerja.realisasi_opd_service.renja.domain.RenjaProgramOpd;
import cc.kertaskerja.realisasi_opd_service.renja.domain.RenjaKegiatanOpd;
import cc.kertaskerja.realisasi_opd_service.renja.domain.RenjaSubKegiatanOpd;
import cc.kertaskerja.integration.penetapan.PenetapanRenjaIndividuClient;
import cc.kertaskerja.integration.penetapan.renja.PenetapanRenjaIndividu;
import cc.kertaskerja.realisasi_individu_service.renja.web.PenetapanRenjaIndividuResponse;
import cc.kertaskerja.integration.upload.UploadClient;
import cc.kertaskerja.integration.kepegawaian.PegawaiClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class RenjaIndividuService {
    private static final Logger log = LoggerFactory.getLogger(RenjaIndividuService.class);
    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    private final RenjaProgramIndividuRepository programRepo;
    private final RenjaKegiatanIndividuRepository kegiatanRepo;
    private final RenjaSubKegiatanIndividuRepository subKegiatanRepo;
    private final UploadClient uploadClient;
    private final PegawaiClient pegawaiClient;
    private final PenetapanRenjaIndividuClient penetapanClient;
    private final RenjaOpdService renjaOpdService;

    record CapaianResult(Double capaian, String keteranganCapaian) {
    }

    record RealisasiData(
            Double realisasi,
            Double realisasiPagu,
            String faktorPenunjang,
            String faktorPenghambat,
            String buktiPendukung,
            String keteranganBuktiPendukung,
            String keterangan,
            String jenisRealisasi
    ) {}

    public RenjaIndividuService(
            RenjaProgramIndividuRepository programRepo,
            RenjaKegiatanIndividuRepository kegiatanRepo,
            RenjaSubKegiatanIndividuRepository subKegiatanRepo,
            UploadClient uploadClient,
            PegawaiClient pegawaiClient,
            PenetapanRenjaIndividuClient penetapanClient,
            RenjaOpdService renjaOpdService) {
        this.programRepo = programRepo;
        this.kegiatanRepo = kegiatanRepo;
        this.subKegiatanRepo = subKegiatanRepo;
        this.uploadClient = uploadClient;
        this.pegawaiClient = pegawaiClient;
        this.penetapanClient = penetapanClient;
        this.renjaOpdService = renjaOpdService;
    }

    @Transactional
    public Mono<RenjaIndividuProgramResponse> submitProgram(RenjaIndividuProgramRequest req) {
        return penetapanClient.fetchRenjaIndividu(req.nip(), req.kodeOpd(), Integer.parseInt(req.tahun()), req.levelPegawai())
                .defaultIfEmpty(new PenetapanRenjaIndividu.RenjaIndividuData(req.nip(), null, req.kodeOpd(), Integer.parseInt(req.tahun()), req.levelPegawai(), List.of()))
                .flatMap(penetapanData -> upsertProgram(req, req.kodeProgram())
                        .map(saved -> enrichProgramWithPenetapan(saved, penetapanData)))
                .onErrorResume(e -> {
                    log.warn("Gagal menghubungi penetapan untuk nip={}, kodeOpd={}, tahun={}: {}",
                            req.nip(), req.kodeOpd(), req.tahun(), e.getMessage());
                    return upsertProgram(req, req.kodeProgram()).flatMap(this::enrichProgramResponse);
                })
                .flatMap(res -> syncToProgramOpd(res, req));
    }

    @Transactional
    public Mono<RenjaIndividuKegiatanResponse> submitKegiatan(RenjaIndividuKegiatanRequest req) {
        return penetapanClient.fetchRenjaIndividu(req.nip(), req.kodeOpd(), Integer.parseInt(req.tahun()), req.levelPegawai())
                .defaultIfEmpty(new PenetapanRenjaIndividu.RenjaIndividuData(req.nip(), null, req.kodeOpd(), Integer.parseInt(req.tahun()), req.levelPegawai(), List.of()))
                .flatMap(penetapanData -> upsertKegiatan(req, req.kodeKegiatan())
                        .map(saved -> enrichKegiatanWithPenetapan(saved, penetapanData)))
                .onErrorResume(e -> {
                    log.warn("Gagal menghubungi penetapan untuk nip={}, kodeOpd={}, tahun={}: {}",
                            req.nip(), req.kodeOpd(), req.tahun(), e.getMessage());
                    return upsertKegiatan(req, req.kodeKegiatan()).flatMap(this::enrichKegiatanResponse);
                })
                .flatMap(res -> syncToKegiatanOpd(res, req));
    }

    @Transactional
    public Mono<RenjaIndividuSubKegiatanResponse> submitSubKegiatan(RenjaIndividuSubKegiatanRequest req) {
        return penetapanClient.fetchRenjaIndividu(req.nip(), req.kodeOpd(), Integer.parseInt(req.tahun()), req.levelPegawai())
                .defaultIfEmpty(new PenetapanRenjaIndividu.RenjaIndividuData(req.nip(), null, req.kodeOpd(), Integer.parseInt(req.tahun()), req.levelPegawai(), List.of()))
                .flatMap(penetapanData -> upsertSubKegiatan(req, req.kodeSubKegiatan())
                        .map(saved -> enrichSubKegiatanWithPenetapan(saved, penetapanData)))
                .onErrorResume(e -> {
                    log.warn("Gagal menghubungi penetapan untuk nip={}, kodeOpd={}, tahun={}: {}",
                            req.nip(), req.kodeOpd(), req.tahun(), e.getMessage());
                    return upsertSubKegiatan(req, req.kodeSubKegiatan()).flatMap(this::enrichSubKegiatanResponse);
                })
                .flatMap(res -> syncToSubKegiatanOpd(res, req));
    }

    private Mono<RenjaIndividuProgramResponse> syncToProgramOpd(RenjaIndividuProgramResponse response, RenjaIndividuProgramRequest req) {
        if (renjaOpdService == null) {
            return Mono.just(response);
        }
        Mono<RenjaProgramOpd> syncMono = renjaOpdService.syncRealisasiProgram(
                req.kodeOpd(),
                req.tahun(),
                req.bulan(),
                response.kodeProgram(),
                req.kodeIndikator(),
                req.kodeTarget(),
                req.kodePagu(),
                 req.realisasi() != null ? BigDecimal.valueOf(req.realisasi()) : null
        );
        if (syncMono == null) {
            return Mono.just(response);
        }
        return syncMono
                .then(Mono.just(response))
                .onErrorResume(e -> {
                    log.warn("Gagal sinkronisasi realisasi ke Renja OPD Program untuk kodeProgram={}: {}", req.kodeProgram(), e.getMessage());
                    return Mono.just(response);
                });
    }

    private Mono<RenjaIndividuKegiatanResponse> syncToKegiatanOpd(RenjaIndividuKegiatanResponse response, RenjaIndividuKegiatanRequest req) {
        if (renjaOpdService == null) {
            return Mono.just(response);
        }
        Mono<RenjaKegiatanOpd> syncMono = renjaOpdService.syncRealisasiKegiatan(
                req.kodeOpd(),
                req.tahun(),
                req.bulan(),
                req.kodeKegiatan(),
                req.kodeIndikator(),
                req.kodeTarget(),
                req.kodePagu(),
                 req.realisasi() != null ? BigDecimal.valueOf(req.realisasi()) : null
        );
        if (syncMono == null) {
            return Mono.just(response);
        }
        return syncMono
                .then(Mono.just(response))
                .onErrorResume(e -> {
                    log.warn("Gagal sinkronisasi realisasi ke Renja OPD Kegiatan untuk kodeKegiatan={}: {}", req.kodeKegiatan(), e.getMessage());
                    return Mono.just(response);
                });
    }

    private Mono<RenjaIndividuSubKegiatanResponse> syncToSubKegiatanOpd(RenjaIndividuSubKegiatanResponse response, RenjaIndividuSubKegiatanRequest req) {
        if (renjaOpdService == null) {
            return Mono.just(response);
        }
        Mono<RenjaSubKegiatanOpd> syncMono = renjaOpdService.syncRealisasiSubKegiatan(
                req.kodeOpd(),
                req.tahun(),
                req.bulan(),
                req.kodeSubKegiatan(),
                req.kodeIndikator(),
                req.kodeTarget(),
                req.kodePagu(),
                 req.realisasiTarget() != null ? BigDecimal.valueOf(req.realisasiTarget()) : null,
                 req.realisasiPagu() != null ? BigDecimal.valueOf(req.realisasiPagu()) : null
        );
        if (syncMono == null) {
            return Mono.just(response);
        }
        return syncMono
                .then(Mono.just(response))
                .onErrorResume(e -> {
                    log.warn("Gagal sinkronisasi realisasi ke Renja OPD SubKegiatan untuk kodeSubKegiatan={}: {}", req.kodeSubKegiatan(), e.getMessage());
                    return Mono.just(response);
                });
    }

    public Mono<RenjaProgramIndividu> updateFaktorPenunjangProgram(FaktorPenunjangTargetRenjaProgramRequest req) {
        return updateFaktorPenunjangProgramByCode(req, req.kodeProgram());
    }

    public Mono<RenjaProgramIndividu> updateFaktorPenghambatProgram(FaktorPenghambatTargetRenjaProgramRequest req) {
        return updateFaktorPenghambatProgramByCode(req, req.kodeProgram());
    }

    private Mono<RenjaProgramIndividu> updateFaktorPenunjangProgramByCode(
            FaktorPenunjangTargetRenjaProgramRequest req, String kodeProgram) {
        return programRepo.findAllByKodeOpdAndNipAndTahunAndLevelPegawaiAndBulanAndKodeProgramAndKodeIndikatorAndKodeTargetAndKodePagu(
                        req.kodeOpd(), req.nip(), req.tahun(), req.levelPegawai(), req.bulan(),
                        kodeProgram, req.kodeIndikator(), req.kodeTarget(), req.kodePagu())
                .collectList()
                .flatMap(matches -> {
                    if (matches.isEmpty()) {
                        return Mono.error(new ResponseStatusException(
                                HttpStatus.NOT_FOUND, "Target program individu tidak ditemukan"));
                    }
                    if (matches.size() > 1) {
                        return Mono.error(new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Ditemukan lebih dari satu target program individu dengan identitas yang sama"));
                    }
                    return programRepo.save(matches.get(0).withFaktorPenunjang(req.faktorPenunjang()));
                });
    }

    private Mono<RenjaProgramIndividu> updateFaktorPenghambatProgramByCode(
            FaktorPenghambatTargetRenjaProgramRequest req, String kodeProgram) {
        return programRepo.findAllByKodeOpdAndNipAndTahunAndLevelPegawaiAndBulanAndKodeProgramAndKodeIndikatorAndKodeTargetAndKodePagu(
                        req.kodeOpd(), req.nip(), req.tahun(), req.levelPegawai(), req.bulan(),
                        kodeProgram, req.kodeIndikator(), req.kodeTarget(), req.kodePagu())
                .collectList()
                .flatMap(matches -> {
                    if (matches.isEmpty()) {
                        return Mono.error(new ResponseStatusException(
                                HttpStatus.NOT_FOUND, "Target program individu tidak ditemukan"));
                    }
                    if (matches.size() > 1) {
                        return Mono.error(new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Ditemukan lebih dari satu target program individu dengan identitas yang sama"));
                    }
                    return programRepo.save(matches.get(0).withFaktorPenghambat(req.faktorPenghambat()));
                });
    }

    public Mono<RenjaKegiatanIndividu> updateFaktorPenunjangKegiatan(FaktorPenunjangTargetRenjaKegiatanRequest req) {
        return kegiatanRepo.findByKodeOpdAndKodeKegiatanAndKodeIndikatorAndKodeTargetAndTahunAndBulan(
                        req.kodeOpd(), req.kodeKegiatan(), req.kodeIndikator(), req.kodeTarget(), req.tahun(), req.bulan())
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Target kegiatan individu tidak ditemukan")))
                .flatMap(existing -> kegiatanRepo.save(existing.withFaktorPenunjang(req.faktorPenunjang())));
    }

    public Mono<RenjaKegiatanIndividu> updateFaktorPenghambatKegiatan(FaktorPenghambatTargetRenjaKegiatanRequest req) {
        return kegiatanRepo.findByKodeOpdAndKodeKegiatanAndKodeIndikatorAndKodeTargetAndTahunAndBulan(
                        req.kodeOpd(), req.kodeKegiatan(), req.kodeIndikator(), req.kodeTarget(), req.tahun(), req.bulan())
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Target kegiatan individu tidak ditemukan")))
                .flatMap(existing -> kegiatanRepo.save(existing.withFaktorPenghambat(req.faktorPenghambat())));
    }

    public Mono<RenjaSubKegiatanIndividu> updateFaktorPenunjangSubKegiatan(
            FaktorPenunjangTargetRenjaSubKegiatanRequest req) {
        return subKegiatanRepo.findByKodeOpdAndKodeSubKegiatanAndKodeIndikatorAndKodeTargetAndTahunAndBulan(
                        req.kodeOpd(), req.kodeSubKegiatan(), req.kodeIndikator(), req.kodeTarget(), req.tahun(), req.bulan())
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Target subkegiatan individu tidak ditemukan")))
                .flatMap(existing -> subKegiatanRepo.save(existing.withFaktorPenunjang(req.faktorPenunjang())));
    }

    public Mono<RenjaSubKegiatanIndividu> updateFaktorPenghambatSubKegiatan(
            FaktorPenghambatTargetRenjaSubKegiatanRequest req) {
        return subKegiatanRepo.findByKodeOpdAndKodeSubKegiatanAndKodeIndikatorAndKodeTargetAndTahunAndBulan(
                        req.kodeOpd(), req.kodeSubKegiatan(), req.kodeIndikator(), req.kodeTarget(), req.tahun(), req.bulan())
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Target subkegiatan individu tidak ditemukan")))
                .flatMap(existing -> subKegiatanRepo.save(existing.withFaktorPenghambat(req.faktorPenghambat())));
    }

    public Mono<RenjaProgramIndividu> updateKeteranganProgram(KeteranganTargetRenjaProgramRequest req) {
        return updateKeteranganProgramByCode(req, req.kodeProgram());
    }

    private Mono<RenjaProgramIndividu> updateKeteranganProgramByCode(
            KeteranganTargetRenjaProgramRequest req, String kodeProgram) {
        return programRepo.findAllByKodeOpdAndNipAndTahunAndLevelPegawaiAndBulanAndKodeProgramAndKodeIndikatorAndKodeTargetAndKodePagu(
                        req.kodeOpd(), req.nip(), req.tahun(), req.levelPegawai(), req.bulan(),
                        kodeProgram, req.kodeIndikator(), req.kodeTarget(), req.kodePagu())
                .collectList()
                .flatMap(matches -> {
                    if (matches.size() > 1) {
                        return Mono.error(new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Ditemukan lebih dari satu target program individu dengan identitas yang sama"));
                    }
                    if (matches.size() == 1) {
                        return programRepo.save(matches.get(0).withKeterangan(req.keterangan()));
                    }
                    return programRepo.save(new RenjaProgramIndividu(
                            null,
                            req.kodeOpd(),
                            req.nip(),
                            req.tahun(),
                            req.levelPegawai(),
                            req.bulan(),
                            kodeProgram,
                            req.kodeIndikator(),
                            req.kodeTarget(),
                            req.kodePagu(),
                            null,
                            null,
                            "",
                            "",
                            null,
                            null,
                            req.keterangan(),
                            null,
                            null,
                            null,
                            null));
                });
    }

    public Mono<RenjaKegiatanIndividu> updateKeteranganKegiatan(KeteranganTargetRenjaKegiatanRequest req) {
        return kegiatanRepo.findByKodeOpdAndKodeKegiatanAndKodeIndikatorAndKodeTargetAndTahunAndBulan(
                        req.kodeOpd(), req.kodeKegiatan(), req.kodeIndikator(), req.kodeTarget(), req.tahun(), req.bulan())
                .flatMap(existing -> kegiatanRepo.save(existing.withKeterangan(req.keterangan())))
                .switchIfEmpty(kegiatanRepo.save(new RenjaKegiatanIndividu(
                        null, req.kodeOpd(), req.nip(), req.tahun(), req.levelPegawai(), req.bulan(),
                        req.kodeKegiatan(), req.kodeIndikator(), req.kodeTarget(), req.kodePagu(),
                        null, null, "", "", null, null, req.keterangan(), null, null, null, null)));
    }

    public Mono<RenjaSubKegiatanIndividu> updateKeteranganSubKegiatan(KeteranganTargetRenjaSubKegiatanRequest req) {
        return subKegiatanRepo.findByKodeOpdAndKodeSubKegiatanAndKodeIndikatorAndKodeTargetAndTahunAndBulan(
                        req.kodeOpd(), req.kodeSubKegiatan(), req.kodeIndikator(), req.kodeTarget(), req.tahun(), req.bulan())
                .flatMap(existing -> subKegiatanRepo.save(existing.withKeterangan(req.keterangan())))
                .switchIfEmpty(subKegiatanRepo.save(new RenjaSubKegiatanIndividu(
                        null, req.kodeOpd(), req.nip(), req.tahun(), req.levelPegawai(), req.bulan(),
                        req.kodeSubKegiatan(), req.kodeIndikator(), req.kodeTarget(), req.kodePagu(),
                        null, null, null, "", "", null, null, req.keterangan(), null, null, null, null)));
    }

    public Flux<RenjaIndividuProgramResponse> getProgramByKodeOpdAndNipAndTahunAndBulan(
            String kodeOpd, String nip, String tahun, String levelPegawai, String bulan) {
        return penetapanClient.fetchRenjaIndividu(nip, kodeOpd, Integer.parseInt(tahun), levelPegawai)
                .flatMapMany(penetapanData ->
                        programRepo.findAllByKodeOpdAndNipAndTahunAndBulan(kodeOpd, nip, tahun, bulan)
                                .map(saved -> enrichProgramWithPenetapan(saved, penetapanData)))
                .onErrorResume(e -> {
                    log.warn("Gagal menghubungi penetapan saat search program nip={}, kodeOpd={}, tahun={}: {}",
                            nip, kodeOpd, tahun, e.getMessage());
                    return programRepo.findAllByKodeOpdAndNipAndTahunAndBulan(kodeOpd, nip, tahun, bulan)
                            .flatMap(this::enrichProgramResponse);
                });
    }

    public Flux<RenjaIndividuKegiatanResponse> getKegiatanByKodeOpdAndNipAndTahunAndBulan(
            String kodeOpd, String nip, String tahun, String levelPegawai, String bulan) {
        return penetapanClient.fetchRenjaIndividu(nip, kodeOpd, Integer.parseInt(tahun), levelPegawai)
                .flatMapMany(penetapanData ->
                        kegiatanRepo.findAllByKodeOpdAndNipAndTahunAndBulan(kodeOpd, nip, tahun, bulan)
                                .map(saved -> enrichKegiatanWithPenetapan(saved, penetapanData)))
                .onErrorResume(e -> {
                    log.warn("Gagal menghubungi penetapan saat search kegiatan nip={}, kodeOpd={}, tahun={}: {}",
                            nip, kodeOpd, tahun, e.getMessage());
                    return kegiatanRepo.findAllByKodeOpdAndNipAndTahunAndBulan(kodeOpd, nip, tahun, bulan)
                            .flatMap(this::enrichKegiatanResponse);
                });
    }

    public Flux<RenjaIndividuSubKegiatanResponse> getSubKegiatanByKodeOpdAndNipAndTahunAndBulan(
            String kodeOpd, String nip, String tahun, String levelPegawai, String bulan) {
        return penetapanClient.fetchRenjaIndividu(nip, kodeOpd, Integer.parseInt(tahun), levelPegawai)
                .flatMapMany(penetapanData ->
                        subKegiatanRepo.findAllByKodeOpdAndNipAndTahunAndBulan(kodeOpd, nip, tahun, bulan)
                                .map(saved -> enrichSubKegiatanWithPenetapan(saved, penetapanData)))
                .onErrorResume(e -> {
                    log.warn("Gagal menghubungi penetapan saat search subkegiatan nip={}, kodeOpd={}, tahun={}: {}",
                            nip, kodeOpd, tahun, e.getMessage());
                    return subKegiatanRepo.findAllByKodeOpdAndNipAndTahunAndBulan(kodeOpd, nip, tahun, bulan)
                            .flatMap(this::enrichSubKegiatanResponse);
                });
    }

    public Mono<PenetapanRenjaIndividuResponse> searchProgram(
            String kodeOpd, String tahun, String levelPegawai, String bulan, String levelRole, String nip) {
        java.util.List<String> validRoles = java.util.List.of("LEVEL_1", "LEVEL_2", "LEVEL_3", "LEVEL_4");
        if (!validRoles.contains(levelRole.toUpperCase())) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "levelRole tidak valid"));
        }

        int tahunInt = Integer.parseInt(tahun);

        return pegawaiClient.findPegawaiByNip(nip)
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Pegawai dengan NIP tersebut tidak ditemukan di service Kepegawaian")))
                .flatMap(pegawai -> getPenetapanByNip(nip, kodeOpd, tahunInt, levelPegawai, bulan))
                .onErrorResume(e -> {
                    log.warn("Gagal menghubungi penetapan saat search program nip={}, kodeOpd={}, tahun={}: {}",
                            nip, kodeOpd, tahun, e.getMessage());
                    return Mono.just(new PenetapanRenjaIndividuResponse(
                            nip, null, kodeOpd, tahunInt, levelPegawai, parseInteger(bulan), List.of()
                    ));
                });
    }

    public Mono<PenetapanRenjaIndividuResponse> searchKegiatan(
            String kodeOpd, String tahun, String levelPegawai, String bulan, String levelRole, String nip) {
        java.util.List<String> validRoles = java.util.List.of("LEVEL_1", "LEVEL_2", "LEVEL_3", "LEVEL_4");
        if (!validRoles.contains(levelRole.toUpperCase())) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "levelRole tidak valid"));
        }

        int tahunInt = Integer.parseInt(tahun);

        return pegawaiClient.findPegawaiByNip(nip)
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Pegawai dengan NIP tersebut tidak ditemukan di service Kepegawaian")))
                .flatMap(pegawai -> getPenetapanByNip(nip, kodeOpd, tahunInt, levelPegawai, bulan))
                .onErrorResume(e -> {
                    log.warn("Gagal menghubungi penetapan saat search kegiatan nip={}, kodeOpd={}, tahun={}: {}",
                            nip, kodeOpd, tahun, e.getMessage());
                    return Mono.just(new PenetapanRenjaIndividuResponse(
                            nip, null, kodeOpd, tahunInt, levelPegawai, parseInteger(bulan), List.of()
                    ));
                });
    }

    public Mono<PenetapanRenjaIndividuResponse> searchSubKegiatan(
            String kodeOpd, String tahun, String levelPegawai, String bulan, String levelRole, String nip) {
        java.util.List<String> validRoles = java.util.List.of("LEVEL_1", "LEVEL_2", "LEVEL_3", "LEVEL_4");
        if (!validRoles.contains(levelRole.toUpperCase())) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "levelRole tidak valid"));
        }

        int tahunInt = Integer.parseInt(tahun);

        return pegawaiClient.findPegawaiByNip(nip)
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Pegawai dengan NIP tersebut tidak ditemukan di service Kepegawaian")))
                .flatMap(pegawai -> getPenetapanByNip(nip, kodeOpd, tahunInt, levelPegawai, bulan))
                .onErrorResume(e -> {
                    log.warn("Gagal menghubungi penetapan saat search subkegiatan nip={}, kodeOpd={}, tahun={}: {}",
                            nip, kodeOpd, tahun, e.getMessage());
                    return Mono.just(new PenetapanRenjaIndividuResponse(
                            nip, null, kodeOpd, tahunInt, levelPegawai, parseInteger(bulan), List.of()
                    ));
                });
    }

    public Flux<LaporanRealisasiRenjaProgramIndividuResponse> getLaporanRealisasiProgram(
            String nip, String kodeOpd, String tahun, JenisLaporan jenisLaporan, String bulan) {
        Mono<PenetapanRenjaIndividu.RenjaIndividuData> penetapanMono =
                penetapanClient.fetchRenjaIndividu(nip, kodeOpd, Integer.parseInt(tahun), null);
        return Mono.zip(programRepo.findAllByKodeOpdAndNipAndTahun(kodeOpd, nip, tahun).collectList(),
                        penetapanMono)
                .flatMapMany(tuple -> {
                    List<RenjaProgramIndividu> list = tuple.getT1();
                    PenetapanRenjaIndividu.RenjaIndividuData penetapanData = tuple.getT2();
                    Map<String, java.util.List<RenjaProgramIndividu>> grouped = list.stream()
                            .collect(java.util.stream.Collectors
                                    .groupingBy(t -> t.kodeIndikator() + "|" + t.kodeTarget()));
                    return Flux.fromIterable(grouped.values()).map(groupList -> {
                        RenjaProgramIndividu first = groupList.get(0);
                        String program = first.kodeProgram();
                        String indikatorName = first.kodeIndikator();
                        String targetName = first.kodeTarget();
                        if (penetapanData != null && penetapanData.renjas() != null) {
                            for (PenetapanRenjaIndividu.RenjaData r : safeList(penetapanData.renjas())) {
                                for (PenetapanRenjaIndividu.IndikatorPenetapanData ind : safeList(r.indikatorPrograms())) {
                                    for (PenetapanRenjaIndividu.TargetPenetapanData tgt : safeList(ind.targets())) {
                                        if (first.kodeTarget().equals(tgt.kodeTarget())) {
                                            program = r.namaProgram() != null ? r.namaProgram() : program;
                                            indikatorName = ind.indikator() != null ? ind.indikator() : indikatorName;
                                            targetName = tgt.target() != null ? String.valueOf(tgt.target()) : targetName;
                                            break;
                                        }
                                    }
                                }
                            }
                        }
                        Map<String, Double> listData = buildLaporanData(groupList, jenisLaporan, bulan,
                                item -> item.realisasi() != null ? item.realisasi().doubleValue() : null);
                        Double totalRealisasi = (jenisLaporan == JenisLaporan.TRIWULAN
                                || jenisLaporan == JenisLaporan.TAHUNAN)
                                        ? listData.values().stream()
                                                .mapToDouble(Double::doubleValue)
                                                .sum()
                                        : null;
                        return new LaporanRealisasiRenjaProgramIndividuResponse(tahun, kodeOpd, nip, program,
                            indikatorName, targetName, jenisLaporan, listData,
                            totalRealisasi);
                    });
                });
    }

    public Flux<LaporanRealisasiRenjaKegiatanIndividuResponse> getLaporanRealisasiKegiatan(
            String nip, String kodeOpd, String tahun, JenisLaporan jenisLaporan, String bulan) {
        Mono<PenetapanRenjaIndividu.RenjaIndividuData> penetapanMono =
                penetapanClient.fetchRenjaIndividu(nip, kodeOpd, Integer.parseInt(tahun), null);
        return Mono.zip(kegiatanRepo.findAllByKodeOpdAndNipAndTahun(kodeOpd, nip, tahun).collectList(),
                        penetapanMono)
                .flatMapMany(tuple -> {
                    List<RenjaKegiatanIndividu> list = tuple.getT1();
                    PenetapanRenjaIndividu.RenjaIndividuData penetapanData = tuple.getT2();
                    Map<String, java.util.List<RenjaKegiatanIndividu>> grouped = list.stream()
                            .collect(java.util.stream.Collectors
                                    .groupingBy(t -> t.kodeIndikator() + "|" + t.kodeTarget()));
                    return Flux.fromIterable(grouped.values()).map(groupList -> {
                        RenjaKegiatanIndividu first = groupList.get(0);
                        String kegiatan = first.kodeKegiatan();
                        String indikatorName = first.kodeIndikator();
                        String targetName = first.kodeTarget();
                        if (penetapanData != null && penetapanData.renjas() != null) {
                            for (PenetapanRenjaIndividu.RenjaData r : safeList(penetapanData.renjas())) {
                                for (PenetapanRenjaIndividu.IndikatorPenetapanData ind : safeList(r.indikatorKegiatans())) {
                                    for (PenetapanRenjaIndividu.TargetPenetapanData tgt : safeList(ind.targets())) {
                                        if (first.kodeTarget().equals(tgt.kodeTarget())) {
                                            kegiatan = r.namaKegiatan() != null ? r.namaKegiatan() : kegiatan;
                                            indikatorName = ind.indikator() != null ? ind.indikator() : indikatorName;
                                            targetName = tgt.target() != null ? String.valueOf(tgt.target()) : targetName;
                                            break;
                                        }
                                    }
                                }
                            }
                        }
                        Map<String, Double> listData = buildLaporanData(groupList, jenisLaporan, bulan,
                                item -> item.realisasi() != null ? item.realisasi().doubleValue() : null);
                        Double totalRealisasi = (jenisLaporan == JenisLaporan.TRIWULAN
                                || jenisLaporan == JenisLaporan.TAHUNAN)
                                        ? listData.values().stream()
                                                .mapToDouble(Double::doubleValue)
                                                .sum()
                                        : null;
                        return new LaporanRealisasiRenjaKegiatanIndividuResponse(tahun, kodeOpd, nip, kegiatan,
                            indikatorName, targetName, jenisLaporan, listData,
                            totalRealisasi);
                    });
                });
    }

    public Flux<LaporanRealisasiRenjaSubKegiatanIndividuResponse> getLaporanRealisasiSubKegiatan(
            String nip, String kodeOpd, String tahun, JenisLaporan jenisLaporan, String bulan) {
        Mono<PenetapanRenjaIndividu.RenjaIndividuData> penetapanMono =
                penetapanClient.fetchRenjaIndividu(nip, kodeOpd, Integer.parseInt(tahun), null);
        return Mono.zip(subKegiatanRepo.findAllByKodeOpdAndNipAndTahun(kodeOpd, nip, tahun).collectList(),
                        penetapanMono)
                .flatMapMany(tuple -> {
                    List<RenjaSubKegiatanIndividu> list = tuple.getT1();
                    PenetapanRenjaIndividu.RenjaIndividuData penetapanData = tuple.getT2();
                    Map<String, java.util.List<RenjaSubKegiatanIndividu>> grouped = list.stream()
                            .collect(java.util.stream.Collectors
                                    .groupingBy(t -> t.kodeIndikator() + "|" + t.kodeTarget()));
                    return Flux.fromIterable(grouped.values()).map(groupList -> {
                        RenjaSubKegiatanIndividu first = groupList.get(0);
                        String subKegiatan = first.kodeSubKegiatan();
                        String indikatorName = first.kodeIndikator();
                        String targetName = first.kodeTarget();
                        if (penetapanData != null && penetapanData.renjas() != null) {
                            for (PenetapanRenjaIndividu.RenjaData r : safeList(penetapanData.renjas())) {
                                for (PenetapanRenjaIndividu.IndikatorPenetapanData ind : safeList(r.indikatorSubkegiatans())) {
                                    for (PenetapanRenjaIndividu.TargetPenetapanData tgt : safeList(ind.targets())) {
                                        if (first.kodeTarget().equals(tgt.kodeTarget())) {
                                            subKegiatan = r.namaSubkegiatan() != null ? r.namaSubkegiatan() : subKegiatan;
                                            indikatorName = ind.indikator() != null ? ind.indikator() : indikatorName;
                                            targetName = tgt.target() != null ? String.valueOf(tgt.target()) : targetName;
                                            break;
                                        }
                                    }
                                }
                            }
                        }
                        Map<String, Double> listData = buildLaporanData(groupList, jenisLaporan, bulan,
                                item -> item.realisasiTarget() != null ? item.realisasiTarget().doubleValue() : null);
                        Double totalRealisasi = (jenisLaporan == JenisLaporan.TRIWULAN
                                || jenisLaporan == JenisLaporan.TAHUNAN)
                                        ? listData.values().stream()
                                                .mapToDouble(Double::doubleValue)
                                                .sum()
                                        : null;
                        return new LaporanRealisasiRenjaSubKegiatanIndividuResponse(tahun, kodeOpd, nip,
                            subKegiatan,
                            indikatorName, targetName,
                            jenisLaporan, listData, totalRealisasi);
                    });
                });
    }

    public Flux<LaporanRealisasiRenjaProgramIndividuResponse> getLaporanRealisasiProgramByOpd(
            String kodeOpd, String tahun, JenisLaporan jenisLaporan, String bulan, String levelRole, String nip) {
        java.util.List<String> validRoles = java.util.List.of("LEVEL_1", "LEVEL_2", "LEVEL_3", "LEVEL_4");
        if (!validRoles.contains(levelRole.toUpperCase())) {
            return Flux.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "levelRole tidak valid"));
        }

        return pegawaiClient.findPegawaiByNip(nip)
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Pegawai dengan NIP tersebut tidak ditemukan di service Kepegawaian")))
                .flatMapMany(pegawai -> {
                    Mono<PenetapanRenjaIndividu.RenjaIndividuData> penetapanMono =
                            penetapanClient.fetchRenjaIndividu(nip, kodeOpd, Integer.parseInt(tahun), null);
                    return Mono.zip(programRepo.findAllByKodeOpdAndNipAndTahun(kodeOpd, nip, tahun).collectList(),
                                    penetapanMono)
                            .flatMapMany(tuple -> {
                                List<RenjaProgramIndividu> list = tuple.getT1();
                                PenetapanRenjaIndividu.RenjaIndividuData penetapanData = tuple.getT2();
                                Map<String, java.util.List<RenjaProgramIndividu>> grouped = list.stream()
                                        .collect(java.util.stream.Collectors
                                                .groupingBy(t -> t.nip() + "|" + t.kodeIndikator() + "|" + t.kodeTarget()));
                                return Flux.fromIterable(grouped.values()).map(groupList -> {
                                    RenjaProgramIndividu first = groupList.get(0);
                                    String program = first.kodeProgram();
                                    String indikatorName = first.kodeIndikator();
                                    String targetName = first.kodeTarget();
                                    if (penetapanData != null && penetapanData.renjas() != null) {
                                        for (PenetapanRenjaIndividu.RenjaData r : safeList(penetapanData.renjas())) {
                                            for (PenetapanRenjaIndividu.IndikatorPenetapanData ind : safeList(r.indikatorPrograms())) {
                                                for (PenetapanRenjaIndividu.TargetPenetapanData tgt : safeList(ind.targets())) {
                                                    if (first.kodeTarget().equals(tgt.kodeTarget())) {
                                                        program = r.namaProgram() != null ? r.namaProgram() : program;
                                                        indikatorName = ind.indikator() != null ? ind.indikator() : indikatorName;
                                                        targetName = tgt.target() != null ? String.valueOf(tgt.target()) : targetName;
                                                        break;
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Map<String, Double> listData = buildLaporanData(groupList, jenisLaporan, bulan,
                                            item -> item.realisasi() != null ? item.realisasi().doubleValue() : null);
                                    Double totalRealisasi = (jenisLaporan == JenisLaporan.TRIWULAN
                                            || jenisLaporan == JenisLaporan.TAHUNAN)
                                                    ? listData.values().stream()
                                                            .mapToDouble(Double::doubleValue)
                                                            .sum()
                                                    : null;
                                    return new LaporanRealisasiRenjaProgramIndividuResponse(tahun, kodeOpd, first.nip(),
                                            program, indikatorName, targetName,
                                            jenisLaporan, listData, totalRealisasi);
                                });
                            });
                });
    }

    public Flux<LaporanRealisasiRenjaKegiatanIndividuResponse> getLaporanRealisasiKegiatanByOpd(
            String kodeOpd, String tahun, JenisLaporan jenisLaporan, String bulan, String levelRole, String nip) {
        java.util.List<String> validRoles = java.util.List.of("LEVEL_1", "LEVEL_2", "LEVEL_3", "LEVEL_4");
        if (!validRoles.contains(levelRole.toUpperCase())) {
            return Flux.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "levelRole tidak valid"));
        }

        return pegawaiClient.findPegawaiByNip(nip)
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Pegawai dengan NIP tersebut tidak ditemukan di service Kepegawaian")))
                .flatMapMany(pegawai -> {
                    Mono<PenetapanRenjaIndividu.RenjaIndividuData> penetapanMono =
                            penetapanClient.fetchRenjaIndividu(nip, kodeOpd, Integer.parseInt(tahun), null);
                    return Mono.zip(kegiatanRepo.findAllByKodeOpdAndNipAndTahun(kodeOpd, nip, tahun).collectList(),
                                    penetapanMono)
                            .flatMapMany(tuple -> {
                                List<RenjaKegiatanIndividu> list = tuple.getT1();
                                PenetapanRenjaIndividu.RenjaIndividuData penetapanData = tuple.getT2();
                                Map<String, java.util.List<RenjaKegiatanIndividu>> grouped = list.stream()
                                        .collect(java.util.stream.Collectors
                                                .groupingBy(t -> t.nip() + "|" + t.kodeIndikator() + "|" + t.kodeTarget()));
                                return Flux.fromIterable(grouped.values()).map(groupList -> {
                                    RenjaKegiatanIndividu first = groupList.get(0);
                                    String kegiatan = first.kodeKegiatan();
                                    String indikatorName = first.kodeIndikator();
                                    String targetName = first.kodeTarget();
                                    if (penetapanData != null && penetapanData.renjas() != null) {
                                        for (PenetapanRenjaIndividu.RenjaData r : safeList(penetapanData.renjas())) {
                                            for (PenetapanRenjaIndividu.IndikatorPenetapanData ind : safeList(r.indikatorKegiatans())) {
                                                for (PenetapanRenjaIndividu.TargetPenetapanData tgt : safeList(ind.targets())) {
                                                    if (first.kodeTarget().equals(tgt.kodeTarget())) {
                                                        kegiatan = r.namaKegiatan() != null ? r.namaKegiatan() : kegiatan;
                                                        indikatorName = ind.indikator() != null ? ind.indikator() : indikatorName;
                                                        targetName = tgt.target() != null ? String.valueOf(tgt.target()) : targetName;
                                                        break;
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Map<String, Double> listData = buildLaporanData(groupList, jenisLaporan, bulan,
                                            item -> item.realisasi() != null ? item.realisasi().doubleValue() : null);
                                    Double totalRealisasi = (jenisLaporan == JenisLaporan.TRIWULAN
                                            || jenisLaporan == JenisLaporan.TAHUNAN)
                                                    ? listData.values().stream()
                                                            .mapToDouble(Double::doubleValue)
                                                            .sum()
                                                    : null;
                                    return new LaporanRealisasiRenjaKegiatanIndividuResponse(tahun, kodeOpd, first.nip(),
                                            kegiatan, indikatorName, targetName,
                                            jenisLaporan, listData, totalRealisasi);
                                });
                            });
                });
    }

    public Flux<LaporanRealisasiRenjaSubKegiatanIndividuResponse> getLaporanRealisasiSubKegiatanByOpd(
            String kodeOpd, String tahun, JenisLaporan jenisLaporan, String bulan, String levelRole, String nip) {
        java.util.List<String> validRoles = java.util.List.of("LEVEL_1", "LEVEL_2", "LEVEL_3", "LEVEL_4");
        if (!validRoles.contains(levelRole.toUpperCase())) {
            return Flux.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "levelRole tidak valid"));
        }

        return pegawaiClient.findPegawaiByNip(nip)
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Pegawai dengan NIP tersebut tidak ditemukan di service Kepegawaian")))
                .flatMapMany(pegawai -> {
                    Mono<PenetapanRenjaIndividu.RenjaIndividuData> penetapanMono =
                            penetapanClient.fetchRenjaIndividu(nip, kodeOpd, Integer.parseInt(tahun), null);
                    return Mono.zip(subKegiatanRepo.findAllByKodeOpdAndNipAndTahun(kodeOpd, nip, tahun).collectList(),
                                    penetapanMono)
                            .flatMapMany(tuple -> {
                                List<RenjaSubKegiatanIndividu> list = tuple.getT1();
                                PenetapanRenjaIndividu.RenjaIndividuData penetapanData = tuple.getT2();
                                Map<String, java.util.List<RenjaSubKegiatanIndividu>> grouped = list.stream()
                                        .collect(java.util.stream.Collectors
                                                .groupingBy(t -> t.nip() + "|" + t.kodeIndikator() + "|" + t.kodeTarget()));
                                return Flux.fromIterable(grouped.values()).map(groupList -> {
                                    RenjaSubKegiatanIndividu first = groupList.get(0);
                                    String subKegiatan = first.kodeSubKegiatan();
                                    String indikatorName = first.kodeIndikator();
                                    String targetName = first.kodeTarget();
                                    if (penetapanData != null && penetapanData.renjas() != null) {
                                        for (PenetapanRenjaIndividu.RenjaData r : safeList(penetapanData.renjas())) {
                                            for (PenetapanRenjaIndividu.IndikatorPenetapanData ind : safeList(r.indikatorSubkegiatans())) {
                                                for (PenetapanRenjaIndividu.TargetPenetapanData tgt : safeList(ind.targets())) {
                                                    if (first.kodeTarget().equals(tgt.kodeTarget())) {
                                                        subKegiatan = r.namaSubkegiatan() != null ? r.namaSubkegiatan() : subKegiatan;
                                                        indikatorName = ind.indikator() != null ? ind.indikator() : indikatorName;
                                                        targetName = tgt.target() != null ? String.valueOf(tgt.target()) : targetName;
                                                        break;
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Map<String, Double> listData = buildLaporanData(groupList, jenisLaporan, bulan,
                                            item -> item.realisasiTarget() != null ? item.realisasiTarget().doubleValue() : null);
                                    Double totalRealisasi = (jenisLaporan == JenisLaporan.TRIWULAN
                                            || jenisLaporan == JenisLaporan.TAHUNAN)
                                                    ? listData.values().stream()
                                                            .mapToDouble(Double::doubleValue)
                                                            .sum()
                                                    : null;
                                    return new LaporanRealisasiRenjaSubKegiatanIndividuResponse(tahun, kodeOpd, first.nip(),
                                            subKegiatan,
                                            indikatorName, targetName,
                                            jenisLaporan, listData, totalRealisasi);
                                });
                            });
                });
    }

    private Mono<RenjaProgramIndividu> upsertProgram(RenjaIndividuProgramRequest req, String kodeProgram) {
        String kodePagu = req.kodePagu() != null ? req.kodePagu() : "";
        String jenisRealisasi = req.jenisRealisasi() != null ? req.jenisRealisasi().name() : null;
        return programRepo.findAllByKodeOpdAndNipAndTahunAndLevelPegawaiAndBulanAndKodeProgramAndKodeIndikatorAndKodeTargetAndKodePagu(
                        req.kodeOpd(), req.nip(), req.tahun(), req.levelPegawai(), req.bulan(),
                        kodeProgram, req.kodeIndikator(), req.kodeTarget(), kodePagu)
                .collectList()
                .flatMap(matches -> {
                    if (matches.size() > 1) {
                        return Mono.error(new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Ditemukan lebih dari satu target program individu dengan identitas yang sama"));
                    }
                    if (matches.size() == 1) {
                        var existing = matches.get(0);
                        return programRepo.save(new RenjaProgramIndividu(
                                existing.id(), req.kodeOpd(), req.nip(),
                                req.tahun(),
                                req.levelPegawai(),
                                req.bulan(),
                                kodeProgram,
                                req.kodeIndikator(),
                                req.kodeTarget(), kodePagu,
                                req.realisasi() != null ? BigDecimal.valueOf(req.realisasi()) : null, jenisRealisasi,
                                existing.faktorPenunjang(), existing.faktorPenghambat(),
                                req.buktiPendukung() != null && !req.buktiPendukung().isBlank() ? req.buktiPendukung() : existing.buktiPendukung(),
                                req.keteranganBuktiPendukung() != null ? req.keteranganBuktiPendukung() : existing.keteranganBuktiPendukung(),
                                req.keterangan() != null ? req.keterangan() : existing.keterangan(),
                                existing.createdDate(), null, existing.createdBy(), null));
                    }
                    return programRepo.save(new RenjaProgramIndividu(
                            null, req.kodeOpd(), req.nip(),
                            req.tahun(),
                            req.levelPegawai(),
                            req.bulan(),
                            kodeProgram,
                            req.kodeIndikator(),
                            req.kodeTarget(), kodePagu,
                            req.realisasi() != null ? BigDecimal.valueOf(req.realisasi()) : null, jenisRealisasi,
                            "", "", req.buktiPendukung(), req.keteranganBuktiPendukung(), req.keterangan(),
                            null, null, null, null));
                });
    }

    private Mono<RenjaKegiatanIndividu> upsertKegiatan(RenjaIndividuKegiatanRequest req, String kodeKegiatan) {
        String kodePagu = req.kodePagu() != null ? req.kodePagu() : "";
        String jenisRealisasi = req.jenisRealisasi() != null ? req.jenisRealisasi().name() : null;
        return kegiatanRepo.findByKodeOpdAndKodeKegiatanAndKodeIndikatorAndKodeTargetAndTahunAndBulan(
                req.kodeOpd(), kodeKegiatan, req.kodeIndikator(), req.kodeTarget(), req.tahun(), req.bulan())
                .flatMap(existing -> kegiatanRepo.save(new RenjaKegiatanIndividu(
                        existing.id(), existing.kodeOpd(), existing.nip(),
                        existing.tahun(), 
                        existing.levelPegawai(), 
                        existing.bulan(),
                        kodeKegiatan,
                        existing.kodeIndikator(),
                        existing.kodeTarget(), existing.kodePagu(),
                         req.realisasi() != null ? BigDecimal.valueOf(req.realisasi()) : null, jenisRealisasi,
                        existing.faktorPenunjang(), existing.faktorPenghambat(),
                        req.buktiPendukung() != null && !req.buktiPendukung().isBlank() ? req.buktiPendukung() : existing.buktiPendukung(),
                        req.keteranganBuktiPendukung() != null ? req.keteranganBuktiPendukung() : existing.keteranganBuktiPendukung(),
                        req.keterangan() != null ? req.keterangan() : existing.keterangan(),
                        existing.createdDate(), null, existing.createdBy(), null)))
                .switchIfEmpty(Mono.defer(() -> kegiatanRepo.save(new RenjaKegiatanIndividu(
                        null, req.kodeOpd(), req.nip(),
                        req.tahun(), 
                        req.levelPegawai(), 
                        req.bulan(),
                        kodeKegiatan,
                        req.kodeIndikator(),
                        req.kodeTarget(), kodePagu,
                         req.realisasi() != null ? BigDecimal.valueOf(req.realisasi()) : null, jenisRealisasi,
                        "", "", req.buktiPendukung(), req.keteranganBuktiPendukung(), req.keterangan(),
                        null, null, null, null))));
    }

    private Mono<RenjaSubKegiatanIndividu> upsertSubKegiatan(RenjaIndividuSubKegiatanRequest req, String kodeSubKegiatan) {
        String kodePagu = req.kodePagu() != null ? req.kodePagu() : "";
        String jenisRealisasi = req.jenisRealisasi() != null ? req.jenisRealisasi().name() : null;
        return subKegiatanRepo.findByKodeOpdAndKodeSubKegiatanAndKodeIndikatorAndKodeTargetAndTahunAndBulan(
                req.kodeOpd(), kodeSubKegiatan, req.kodeIndikator(), req.kodeTarget(), req.tahun(), req.bulan())
                .flatMap(existing -> subKegiatanRepo.save(new RenjaSubKegiatanIndividu(
                        existing.id(), existing.kodeOpd(), existing.nip(),
                        existing.tahun(),
                        existing.levelPegawai(), 
                        existing.bulan(),
                        kodeSubKegiatan,
                        existing.kodeIndikator(),
                        existing.kodeTarget(), existing.kodePagu(),
                         req.realisasiTarget() != null ? BigDecimal.valueOf(req.realisasiTarget()) : null,
                         req.realisasiPagu() != null ? BigDecimal.valueOf(req.realisasiPagu()) : null,
                        jenisRealisasi,
                        existing.faktorPenunjang(), existing.faktorPenghambat(),
                        req.buktiPendukung() != null && !req.buktiPendukung().isBlank() ? req.buktiPendukung() : existing.buktiPendukung(),
                        req.keteranganBuktiPendukung() != null ? req.keteranganBuktiPendukung() : existing.keteranganBuktiPendukung(),
                        req.keterangan() != null ? req.keterangan() : existing.keterangan(),
                        existing.createdDate(), null, existing.createdBy(), null)))
                .switchIfEmpty(Mono.defer(() -> subKegiatanRepo.save(new RenjaSubKegiatanIndividu(
                        null, req.kodeOpd(), req.nip(),
                        req.tahun(),
                        req.levelPegawai(),
                        req.bulan(),
                        kodeSubKegiatan,
                        req.kodeIndikator(),
                        req.kodeTarget(), kodePagu,
                         req.realisasiTarget() != null ? BigDecimal.valueOf(req.realisasiTarget()) : null,
                         req.realisasiPagu() != null ? BigDecimal.valueOf(req.realisasiPagu()) : null,
                        jenisRealisasi,
                        "", "", req.buktiPendukung(), req.keteranganBuktiPendukung(), req.keterangan(),
                        null, null, null, null))));
    }

    private RenjaIndividuProgramResponse enrichProgramWithPenetapan(
            RenjaProgramIndividu saved,
            PenetapanRenjaIndividu.RenjaIndividuData data
    ) {
        if (data == null || data.renjas() == null) {
            return buildFallbackProgramResponse(saved);
        }
        for (PenetapanRenjaIndividu.RenjaData r : safeList(data.renjas())) {
            for (PenetapanRenjaIndividu.IndikatorPenetapanData ind : safeList(r.indikatorPrograms())) {
                for (PenetapanRenjaIndividu.TargetPenetapanData tgt : safeList(ind.targets())) {
                    if (saved.kodeTarget().equals(tgt.kodeTarget())) {
                        Double realisasi = saved.realisasi() != null ? saved.realisasi().doubleValue() : null;
                        var capaianResult = hitungCapaian(realisasi, tgt.target());
                        return new RenjaIndividuProgramResponse(
                                saved.id(), saved.kodeOpd(), saved.tahun(), saved.bulan(), saved.nip(),
                                saved.kodeProgram(), r.namaProgram(), saved.kodeIndikator(),
                                ind.indikator(), saved.kodeTarget(),
                                saved.kodePagu(), r.paguProgram() != null ? r.paguProgram().doubleValue() : null,
                                tgt.target(),
                                realisasi,
                                saved.jenisRealisasi(),
                                capaianResult.capaian(), capaianResult.keteranganCapaian(),
                                saved.faktorPenunjang(), saved.faktorPenghambat(), saved.buktiPendukung(), saved.keterangan(),
                                saved.createdBy(), saved.lastModifiedBy()
                        );
                    }
                }
            }
        }
        return buildFallbackProgramResponse(saved);
    }

    private Mono<RenjaIndividuProgramResponse> enrichProgramResponse(RenjaProgramIndividu saved) {
        return Mono.just(buildFallbackProgramResponse(saved));
    }

    private RenjaIndividuProgramResponse buildFallbackProgramResponse(RenjaProgramIndividu saved) {
        return new RenjaIndividuProgramResponse(
                saved.id(), saved.kodeOpd(), saved.tahun(), saved.bulan(), saved.nip(),
                saved.kodeProgram(), null, saved.kodeIndikator(),
                null, saved.kodeTarget(),
                saved.kodePagu(), null,
                null,
                saved.realisasi() != null ? saved.realisasi().doubleValue() : null,
                saved.jenisRealisasi(),
                null, null,
                saved.faktorPenunjang(), saved.faktorPenghambat(), saved.buktiPendukung(), saved.keterangan(),
                saved.createdBy(), saved.lastModifiedBy());
    }

    private RenjaIndividuKegiatanResponse enrichKegiatanWithPenetapan(
            RenjaKegiatanIndividu saved,
            PenetapanRenjaIndividu.RenjaIndividuData data
    ) {
        if (data == null || data.renjas() == null) {
            return buildFallbackKegiatanResponse(saved);
        }
        for (PenetapanRenjaIndividu.RenjaData r : safeList(data.renjas())) {
            for (PenetapanRenjaIndividu.IndikatorPenetapanData ind : safeList(r.indikatorKegiatans())) {
                for (PenetapanRenjaIndividu.TargetPenetapanData tgt : safeList(ind.targets())) {
                    if (saved.kodeTarget().equals(tgt.kodeTarget())) {
                        Double realisasi = saved.realisasi() != null ? saved.realisasi().doubleValue() : null;
                        var capaianResult = hitungCapaian(realisasi, tgt.target());
                        return new RenjaIndividuKegiatanResponse(
                                saved.id(), saved.kodeOpd(), saved.tahun(), saved.bulan(), saved.nip(),
                                saved.kodeKegiatan(), r.namaKegiatan(), saved.kodeIndikator(),
                                ind.indikator(), saved.kodeTarget(),
                                saved.kodePagu(), r.paguKegiatan() != null ? r.paguKegiatan().doubleValue() : null,
                                tgt.target(),
                                realisasi,
                                saved.jenisRealisasi(),
                                capaianResult.capaian(), capaianResult.keteranganCapaian(),
                                saved.faktorPenunjang(), saved.faktorPenghambat(), saved.buktiPendukung(), saved.keterangan(),
                                saved.createdBy(), saved.lastModifiedBy()
                        );
                    }
                }
            }
        }
        return buildFallbackKegiatanResponse(saved);
    }

    private Mono<RenjaIndividuKegiatanResponse> enrichKegiatanResponse(RenjaKegiatanIndividu saved) {
        return Mono.just(buildFallbackKegiatanResponse(saved));
    }

    private RenjaIndividuKegiatanResponse buildFallbackKegiatanResponse(RenjaKegiatanIndividu saved) {
        return new RenjaIndividuKegiatanResponse(
                saved.id(), saved.kodeOpd(), saved.tahun(), saved.bulan(), saved.nip(),
                saved.kodeKegiatan(), null, saved.kodeIndikator(),
                null, saved.kodeTarget(),
                saved.kodePagu(), null,
                null,
                saved.realisasi() != null ? saved.realisasi().doubleValue() : null,
                saved.jenisRealisasi(),
                null, null,
                saved.faktorPenunjang(), saved.faktorPenghambat(), saved.buktiPendukung(), saved.keterangan(),
                saved.createdBy(), saved.lastModifiedBy());
    }

    private RenjaIndividuSubKegiatanResponse enrichSubKegiatanWithPenetapan(
            RenjaSubKegiatanIndividu saved,
            PenetapanRenjaIndividu.RenjaIndividuData data
    ) {
        if (data == null || data.renjas() == null) {
            return buildFallbackSubKegiatanResponse(saved);
        }
        for (PenetapanRenjaIndividu.RenjaData r : safeList(data.renjas())) {
            for (PenetapanRenjaIndividu.IndikatorPenetapanData ind : safeList(r.indikatorSubkegiatans())) {
                for (PenetapanRenjaIndividu.TargetPenetapanData tgt : safeList(ind.targets())) {
                    if (saved.kodeTarget().equals(tgt.kodeTarget())) {
                        Double realisasiTarget = saved.realisasiTarget() != null ? saved.realisasiTarget().doubleValue() : null;
                        Double realisasiPagu = saved.realisasiPagu() != null ? saved.realisasiPagu().doubleValue() : null;
                        Double targetPagu = r.paguSubkegiatan() != null ? r.paguSubkegiatan().doubleValue() : null;
                        var capaianTargetResult = hitungCapaian(realisasiTarget, tgt.target());
                        var capaianPaguResult = hitungCapaian(realisasiPagu, targetPagu);
                        return new RenjaIndividuSubKegiatanResponse(
                                saved.id(), saved.kodeOpd(), saved.tahun(), saved.bulan(), saved.nip(),
                                saved.kodeSubKegiatan(), r.namaSubkegiatan(), saved.kodeIndikator(),
                                ind.indikator(), saved.kodeTarget(),
                                saved.kodePagu(), targetPagu,
                                tgt.target(),
                                realisasiTarget,
                                realisasiPagu,
                                saved.jenisRealisasi(),
                                capaianTargetResult.capaian(), capaianTargetResult.keteranganCapaian(),
                                capaianPaguResult.capaian(), capaianPaguResult.keteranganCapaian(),
                                saved.faktorPenunjang(), saved.faktorPenghambat(), saved.buktiPendukung(), saved.keterangan(),
                                saved.createdBy(), saved.lastModifiedBy()
                        );
                    }
                }
            }
        }
        return buildFallbackSubKegiatanResponse(saved);
    }

    private Mono<RenjaIndividuSubKegiatanResponse> enrichSubKegiatanResponse(RenjaSubKegiatanIndividu saved) {
        return Mono.just(buildFallbackSubKegiatanResponse(saved));
    }

    private RenjaIndividuSubKegiatanResponse buildFallbackSubKegiatanResponse(RenjaSubKegiatanIndividu saved) {
        return new RenjaIndividuSubKegiatanResponse(
                saved.id(), saved.kodeOpd(), saved.tahun(), saved.bulan(), saved.nip(),
                saved.kodeSubKegiatan(), null, saved.kodeIndikator(),
                null, saved.kodeTarget(),
                saved.kodePagu(), null,
                null,
                saved.realisasiTarget() != null ? saved.realisasiTarget().doubleValue() : null,
                saved.realisasiPagu() != null ? saved.realisasiPagu().doubleValue() : null,
                saved.jenisRealisasi(),
                null, null,
                null, null,
                saved.faktorPenunjang(), saved.faktorPenghambat(), saved.buktiPendukung(), saved.keterangan(),
                saved.createdBy(), saved.lastModifiedBy());
    }

    // hitung capaian ditaruh di service agar lebih simple karena di renja individu
    // ada 3 domain
    static CapaianResult hitungCapaian(Double realisasi, Double target) {
        if (target == null || target == 0 || realisasi == null || realisasi == 0) {
            return new CapaianResult(0.0, null);
        }
        double calculated = realisasi / target * 100;
        String keterangan = null;
        if (calculated > 100) {
            keterangan = "nilai capaian lebih dari 100% (" + String.format("%.2f%%", calculated) + ")";
            // nilai default capaian ketika lebih dari 100% menjadi 100%
            calculated = 100.0;
        }
        return new CapaianResult(calculated, keterangan);
    }

    private <T> Map<String, Double> buildLaporanData(
            java.util.List<T> list,
            JenisLaporan jenisLaporan,
            String bulan,
            Function<T, Double> nilaiExtractor) {
        return switch (jenisLaporan) {
            case BULANAN -> {
                if (bulan == null || bulan.isBlank()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Parameter bulan wajib diisi untuk laporan BULANAN");
                }
                double total = list.stream()
                        .filter(item -> bulan.equals(extractBulan(item)))
                        .map(nilaiExtractor)
                        .filter(nilai -> nilai != null)
                        .mapToDouble(Double::doubleValue)
                        .sum();
                yield Map.of(bulan, total);
            }
            case TRIWULAN -> hitungTriwulanKumulatif(list, nilaiExtractor);
            case TAHUNAN -> hitungBulanKumulatif(list, nilaiExtractor);
        };
    }

    private String extractBulan(Object item) {
        if (item instanceof RenjaProgramIndividu program) {
            return program.bulan();
        }
        if (item instanceof RenjaKegiatanIndividu kegiatan) {
            return kegiatan.bulan();
        }
        if (item instanceof RenjaSubKegiatanIndividu subKegiatan) {
            return subKegiatan.bulan();
        }
        throw new IllegalArgumentException("Tipe data laporan tidak didukung");
    }

    private <T> Map<String, Double> hitungTriwulanKumulatif(
            java.util.List<T> list,
            Function<T, Double> nilaiExtractor) {
        Map<String, Double> triwulanMap = new TreeMap<>();
        for (int triwulan = 1; triwulan <= 4; triwulan++) {
            int awalBulan = (triwulan - 1) * 3 + 1;
            int akhirBulan = triwulan * 3;
            boolean adaData = list.stream()
                    .filter(item -> nilaiExtractor.apply(item) != null)
                    .anyMatch(item -> {
                        int b = Integer.parseInt(extractBulan(item));
                        return b >= awalBulan && b <= akhirBulan;
                    });
            if (adaData) {
                double kumulatif = list.stream()
                        .filter(item -> nilaiExtractor.apply(item) != null)
                        .filter(item -> Integer.parseInt(extractBulan(item)) <= akhirBulan)
                        .mapToDouble(nilaiExtractor::apply)
                        .sum();
                triwulanMap.put(String.valueOf(triwulan), kumulatif);
            }
        }
        return triwulanMap;
    }

    private <T> Map<String, Double> hitungBulanKumulatif(
            java.util.List<T> list,
            Function<T, Double> nilaiExtractor) {
        TreeMap<Integer, Double> bulanMap = new TreeMap<>();
        for (T item : list) {
            Double nilai = nilaiExtractor.apply(item);
            if (nilai == null) {
                continue;
            }
            int noBulan = Integer.parseInt(extractBulan(item));
            bulanMap.merge(noBulan, nilai, Double::sum);
        }
        Map<String, Double> result = new TreeMap<>();
        for (var entry : bulanMap.entrySet()) {
            result.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        return result;
    }

    public Mono<String> uploadFile(FilePart file) {
        return uploadClient.uploadFile(file)
                .map(UploadClient.UploadMetadata::url);
    }

    // ========================================================================
    // Penetapan Integration
    // ========================================================================

    public Mono<PenetapanRenjaIndividuResponse> getPenetapanByNip(String nip, String kodeOpd, int tahun, String levelPegawai, String bulan) {
        return penetapanClient.fetchRenjaIndividu(nip, kodeOpd, tahun, levelPegawai)
                .flatMap(data -> {
                    if (bulan == null || bulan.isBlank()) {
                        return Mono.just(mapWithoutRealisasi(data, nip, kodeOpd, tahun, levelPegawai));
                    }
                    return fetchRealisasiAndMerge(data, nip, kodeOpd, tahun, levelPegawai, bulan);
                })
                .defaultIfEmpty(new PenetapanRenjaIndividuResponse(
                        nip, null, kodeOpd, tahun, levelPegawai, parseInteger(bulan), List.of()
                ));
    }

    public Mono<String> syncPenetapanRenjaIndividu(String nip, String kodeOpd, int tahun, String levelPegawai) {
        return penetapanClient.syncRenjaIndividu(nip, kodeOpd, tahun, levelPegawai);
    }

    private Mono<PenetapanRenjaIndividuResponse> fetchRealisasiAndMerge(
            PenetapanRenjaIndividu.RenjaIndividuData data,
            String nip, String kodeOpd, int tahun, String levelPegawai, String bulan
    ) {
        String tahunStr = String.valueOf(tahun);

        Mono<Map<String, RealisasiData>> programRealisasiMap = programRepo.findAllByKodeOpdAndNipAndTahunAndBulan(kodeOpd, nip, tahunStr, bulan)
                .collectMap(RenjaProgramIndividu::kodeTarget,
                        t -> new RealisasiData(
                                t.realisasi() != null ? t.realisasi().doubleValue() : null,
                                null,
                                t.faktorPenunjang(), t.faktorPenghambat(), t.buktiPendukung(),
                                t.keteranganBuktiPendukung(), t.keterangan(), t.jenisRealisasi()));

        Mono<Map<String, RealisasiData>> kegiatanRealisasiMap = kegiatanRepo.findAllByKodeOpdAndNipAndTahunAndBulan(kodeOpd, nip, tahunStr, bulan)
                .collectMap(RenjaKegiatanIndividu::kodeTarget,
                        t -> new RealisasiData(
                                t.realisasi() != null ? t.realisasi().doubleValue() : null,
                                null,
                                t.faktorPenunjang(), t.faktorPenghambat(), t.buktiPendukung(),
                                t.keteranganBuktiPendukung(), t.keterangan(), t.jenisRealisasi()));

        Mono<Map<String, RealisasiData>> subKegiatanRealisasiMap = subKegiatanRepo.findAllByKodeOpdAndNipAndTahunAndBulan(kodeOpd, nip, tahunStr, bulan)
                .collectMap(RenjaSubKegiatanIndividu::kodeTarget,
                        t -> new RealisasiData(
                                t.realisasiTarget() != null ? t.realisasiTarget().doubleValue() : null,
                                t.realisasiPagu() != null ? t.realisasiPagu().doubleValue() : null,
                                t.faktorPenunjang(), t.faktorPenghambat(), t.buktiPendukung(),
                                t.keteranganBuktiPendukung(), t.keterangan(), t.jenisRealisasi()));

        return Mono.zip(programRealisasiMap, kegiatanRealisasiMap, subKegiatanRealisasiMap)
                .map(tuple -> {
                    Map<String, RealisasiData> progMap = tuple.getT1();
                    Map<String, RealisasiData> kegMap = tuple.getT2();
                    Map<String, RealisasiData> subMap = tuple.getT3();

                    List<PenetapanRenjaIndividuResponse.RenjaPenetapanResponse> renjas = safeList(data.renjas()).stream()
                            .map(r -> mergeRenjaWithRealisasi(r, progMap, kegMap, subMap))
                            .toList();

                    return new PenetapanRenjaIndividuResponse(
                            data.pegawaiId() != null ? data.pegawaiId() : nip,
                            data.nama(),
                            data.kodeOpd() != null ? data.kodeOpd() : kodeOpd,
                            data.tahunAktif() != null ? data.tahunAktif() : tahun,
                            data.levelPegawai() != null ? data.levelPegawai() : levelPegawai,
                            parseInteger(bulan),
                            renjas
                    );
                });
    }

    private PenetapanRenjaIndividuResponse mapWithoutRealisasi(
            PenetapanRenjaIndividu.RenjaIndividuData data,
            String nip, String kodeOpd, int tahun, String levelPegawai
    ) {
        List<PenetapanRenjaIndividuResponse.RenjaPenetapanResponse> renjas = safeList(data.renjas()).stream()
                .map(r -> mergeRenjaWithRealisasi(r, Map.of(), Map.of(), Map.of()))
                .toList();

        return new PenetapanRenjaIndividuResponse(
                data.pegawaiId() != null ? data.pegawaiId() : nip,
                data.nama(),
                data.kodeOpd() != null ? data.kodeOpd() : kodeOpd,
                data.tahunAktif() != null ? data.tahunAktif() : tahun,
                data.levelPegawai() != null ? data.levelPegawai() : levelPegawai,
                null,
                renjas
        );
    }

    private PenetapanRenjaIndividuResponse.RenjaPenetapanResponse mergeRenjaWithRealisasi(
            PenetapanRenjaIndividu.RenjaData r,
            Map<String, RealisasiData> progMap,
            Map<String, RealisasiData> kegMap,
            Map<String, RealisasiData> subMap
    ) {
        List<PenetapanRenjaIndividuResponse.IndikatorPenetapanResponse> indProg = safeList(r.indikatorPrograms()).stream()
                .map(i -> mergeIndikatorWithRealisasi(i, progMap, r.paguProgram()))
                .toList();

        List<PenetapanRenjaIndividuResponse.IndikatorPenetapanResponse> indKeg = safeList(r.indikatorKegiatans()).stream()
                .map(i -> mergeIndikatorWithRealisasi(i, kegMap, r.paguKegiatan()))
                .toList();

        List<PenetapanRenjaIndividuResponse.IndikatorPenetapanResponse> indSub = safeList(r.indikatorSubkegiatans()).stream()
                .map(i -> mergeIndikatorWithRealisasi(i, subMap, r.paguSubkegiatan()))
                .toList();

        return new PenetapanRenjaIndividuResponse.RenjaPenetapanResponse(
                r.id(), r.kodePk(), r.levelPk(), r.pegawaiId(), r.namaPegawai(),
                r.kodeProgram(), r.namaProgram(), r.kodePaguProgram(), r.paguProgram(), indProg,
                r.kodeKegiatan(), r.namaKegiatan(), r.kodePaguKegiatan(), r.paguKegiatan(), indKeg,
                r.kodeSubkegiatan(), r.namaSubkegiatan(), r.kodePaguSubkegiatan(), r.paguSubkegiatan(), indSub
        );
    }

    private PenetapanRenjaIndividuResponse.IndikatorPenetapanResponse mergeIndikatorWithRealisasi(
            PenetapanRenjaIndividu.IndikatorPenetapanData i,
            Map<String, RealisasiData> realisasiMap,
            Long pagu
    ) {
        List<PenetapanRenjaIndividuResponse.TargetPenetapanResponse> targets = safeList(i.targets()).stream()
                .map(t -> mergeTargetWithRealisasi(t, realisasiMap, pagu))
                .toList();

        return new PenetapanRenjaIndividuResponse.IndikatorPenetapanResponse(
                i.id(), i.kodeIndikator(), i.indikator(), targets
        );
    }

    private PenetapanRenjaIndividuResponse.TargetPenetapanResponse mergeTargetWithRealisasi(
            PenetapanRenjaIndividu.TargetPenetapanData t,
            Map<String, RealisasiData> realisasiMap,
            Long pagu
    ) {
        RealisasiData data = realisasiMap.get(t.kodeTarget());
        // realisasiTarget = nilai realisasi terhadap target indikator
        Double realisasiTarget = data != null ? data.realisasi() : null;
        Double realisasiPagu = data != null ? data.realisasiPagu() : null;
        // capaianTarget = realisasiTarget / target(penetapan) * 100
        var capaianTargetResult = hitungCapaian(realisasiTarget, t.target());
        // capaianPagu = realisasiPagu / pagu * 100
        Double paguDenominator = pagu != null ? pagu.doubleValue() : t.target();
        var capaianPaguResult = hitungCapaian(realisasiPagu, paguDenominator);
        Double capaianPagu = realisasiPagu != null ? capaianPaguResult.capaian() : null;
        String keteranganCapaianPagu = realisasiPagu != null ? capaianPaguResult.keteranganCapaian() : null;
        return new PenetapanRenjaIndividuResponse.TargetPenetapanResponse(
                t.id(), t.kodeTarget(), t.tahun(), t.target(), t.satuan(),
                realisasiTarget, realisasiPagu,
                capaianTargetResult.capaian(), capaianTargetResult.keteranganCapaian(),
                capaianPagu, keteranganCapaianPagu,
                data != null ? data.faktorPenunjang() : null,
                data != null ? data.faktorPenghambat() : null,
                data != null ? data.buktiPendukung() : null,
                data != null ? data.keteranganBuktiPendukung() : null,
                data != null ? data.keterangan() : null,
                data != null && data.jenisRealisasi() != null ? data.jenisRealisasi() : "NAIK"
        );
    }

    private <T> List<T> safeList(List<T> list) {
        return list != null ? list : List.of();
    }

    private Integer parseInteger(String value) {
        return value == null ? null : Integer.parseInt(value);
    }
}
