package cc.kertaskerja.realisasi_individu_service.renja.domain;

import cc.kertaskerja.integration.kepegawaian.PegawaiClient;
import cc.kertaskerja.integration.penetapan.PenetapanRenjaIndividuClient;
import cc.kertaskerja.integration.penetapan.renja.PenetapanRenjaIndividu;
import cc.kertaskerja.integration.upload.UploadClient;
import cc.kertaskerja.realisasi.domain.JenisRealisasi;
import cc.kertaskerja.realisasi_individu_service.renja.domain.kegiatan.RenjaKegiatanIndividuRepository;
import cc.kertaskerja.realisasi_individu_service.renja.domain.program.RenjaProgramIndividu;
import cc.kertaskerja.realisasi_individu_service.renja.domain.program.RenjaProgramIndividuRepository;
import cc.kertaskerja.realisasi_individu_service.renja.domain.subkegiatan.RenjaSubKegiatanIndividuRepository;
import cc.kertaskerja.realisasi_individu_service.renja.web.program.KeteranganTargetRenjaProgramRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RenjaIndividuServiceTest {

    @Mock
    private RenjaProgramIndividuRepository programRepo;
    @Mock
    private RenjaKegiatanIndividuRepository kegiatanRepo;
    @Mock
    private RenjaSubKegiatanIndividuRepository subKegiatanRepo;
    @Mock
    private UploadClient uploadClient;
    @Mock
    private PegawaiClient pegawaiClient;
    @Mock
    private PenetapanRenjaIndividuClient penetapanClient;
    @Mock
    private cc.kertaskerja.realisasi_opd_service.renja.domain.RenjaOpdService renjaOpdService;

    @InjectMocks
    private RenjaIndividuService renjaIndividuService;

    private PenetapanRenjaIndividu.RenjaIndividuData createPenetapanData() {
        var target = new PenetapanRenjaIndividu.TargetPenetapanData(1L, "TGT-001", 2026, 100.0, "%");
        var indikator = new PenetapanRenjaIndividu.IndikatorPenetapanData(1L, "IND-001", "Indikator Prog", List.of(target));
        var renja = new PenetapanRenjaIndividu.RenjaData(
                10L, "REKIN-PEG-2026-001", 6, "198701252015051001", "PAULUS",
                "8.01.03", "PROGRAM PENINGKATAN PERAN", "PAGU-1", 1000L, List.of(indikator),
                "8.01.03.2.01", "Kegiatan 1", "PAGU-2", 500L, List.of(),
                "8.01.03.2.01.0003", "Subkegiatan 1", "PAGU-3", 200L, List.of()
        );
        return new PenetapanRenjaIndividu.RenjaIndividuData(
                "198701252015051001", "PAULUS", "8.01.0.00.0.00.01.0000", 2026, "level_1", List.of(renja)
        );
    }

    @Test
    void getPenetapanByNip_WithoutBulan_ShouldReturnWithoutRealisasi() {
        when(penetapanClient.fetchRenjaIndividu("198701252015051001", "8.01.0.00.0.00.01.0000", 2026, "level_1"))
                .thenReturn(Mono.just(createPenetapanData()));

        StepVerifier.create(renjaIndividuService.getPenetapanByNip("198701252015051001", "8.01.0.00.0.00.01.0000", 2026, "level_1", null))
                .assertNext(res -> {
                    assertEquals("198701252015051001", res.pegawaiId());
                    assertEquals("PAULUS", res.nama());
                    assertEquals("8.01.0.00.0.00.01.0000", res.kodeOpd());
                    assertEquals(2026, res.tahunAktif());
                    assertEquals("level_1", res.levelPegawai());
                    assertNull(res.bulan());
                    assertEquals(1, res.renjas().size());
                    var tgt = res.renjas().get(0).indikatorPrograms().get(0).targets().get(0);
                    assertNull(tgt.realisasiTarget());
                    assertEquals(0.0, tgt.capaianTarget());
                })
                .verifyComplete();
    }

    @Test
    void getPenetapanByNip_WithBulan_ShouldMergeWithRealisasi() {
        when(penetapanClient.fetchRenjaIndividu("198701252015051001", "8.01.0.00.0.00.01.0000", 2026, "level_1"))
                .thenReturn(Mono.just(createPenetapanData()));

        RenjaProgramIndividu realisasiProg = new RenjaProgramIndividu(
                1L, "8.01.0.00.0.00.01.0000", "198701252015051001", "2026", "level_1", "1",
                "8.01.03", "IND-001", "TGT-001", "PAGU-1",
                BigDecimal.valueOf(50.0), "NAIK",
                "Faktor Penunjang Test", "Faktor Penghambat Test",
                "bukti.pdf", null, null, null, null, null
        );

        when(programRepo.findAllByKodeOpdAndNipAndTahunAndBulan("8.01.0.00.0.00.01.0000", "198701252015051001", "2026", "1"))
                .thenReturn(Flux.just(realisasiProg));
        when(kegiatanRepo.findAllByKodeOpdAndNipAndTahunAndBulan("8.01.0.00.0.00.01.0000", "198701252015051001", "2026", "1"))
                .thenReturn(Flux.empty());
        when(subKegiatanRepo.findAllByKodeOpdAndNipAndTahunAndBulan("8.01.0.00.0.00.01.0000", "198701252015051001", "2026", "1"))
                .thenReturn(Flux.empty());

        StepVerifier.create(renjaIndividuService.getPenetapanByNip("198701252015051001", "8.01.0.00.0.00.01.0000", 2026, "level_1", "1"))
                .assertNext(res -> {
                    assertEquals(1, res.bulan());
                    var tgt = res.renjas().get(0).indikatorPrograms().get(0).targets().get(0);
                    assertEquals(50.0, tgt.realisasiTarget());
                    assertEquals(50.0, tgt.capaianTarget());
                    assertEquals("Faktor Penunjang Test", tgt.faktorPenunjang());
                })
                .verifyComplete();
    }

    @Test
    void syncPenetapanRenjaIndividu_ShouldCallClient() {
        when(penetapanClient.syncRenjaIndividu("198701252015051001", "8.01.0.00.0.00.01.0000", 2026, "level_1"))
                .thenReturn(Mono.just("SUCCESS"));

        StepVerifier.create(renjaIndividuService.syncPenetapanRenjaIndividu("198701252015051001", "8.01.0.00.0.00.01.0000", 2026, "level_1"))
                .expectNext("SUCCESS")
                .verifyComplete();
    }

    @Test
    void submitProgram_ShouldCalculateCapaianFromPenetapanTarget() {
        var req = new cc.kertaskerja.realisasi_individu_service.renja.web.program.RenjaIndividuProgramRequest(
                 "8.01.0.00.0.00.01.0000", "2026", "level_1", "1", "198701252015051001",
                 "REKIN-PEG-2026-04362", "IND-001", "TGT-001", "PAGU-1",
                50.0, JenisRealisasi.NAIK, "bukti.pdf", "keterangan-bukti", "Catatan realisasi"
        );

        when(penetapanClient.fetchRenjaIndividu("198701252015051001", "8.01.0.00.0.00.01.0000", 2026, "level_1"))
                .thenReturn(Mono.just(createPenetapanData()));

        when(programRepo.findAllByKodeOpdAndNipAndTahunAndLevelPegawaiAndBulanAndKodeProgramAndKodeIndikatorAndKodeTargetAndKodePagu(
                "8.01.0.00.0.00.01.0000", "198701252015051001", "2026", "level_1", "1",
                "REKIN-PEG-2026-04362", "IND-001", "TGT-001", "PAGU-1"))
                .thenReturn(Flux.empty());

        RenjaProgramIndividu savedProg = new RenjaProgramIndividu(
                1L, "8.01.0.00.0.00.01.0000", "198701252015051001", "2026", "level_1", "1",
                 "REKIN-PEG-2026-04362", "IND-001", "TGT-001", "PAGU-1",
                BigDecimal.valueOf(50.0), "NAIK",
                "", "", "bukti.pdf", "keterangan-bukti", "Catatan realisasi",
                null, null, null, null
        );
        when(programRepo.save(any(RenjaProgramIndividu.class))).thenReturn(Mono.just(savedProg));

        when(renjaOpdService.syncRealisasiProgram(any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(Mono.empty());

        StepVerifier.create(renjaIndividuService.submitProgram(req))
                .assertNext(res -> {
                    assertEquals(50.0, res.realisasiTarget());
                    assertEquals(100.0, res.target());
                    assertEquals(50.0, res.capaianTarget());
                    assertEquals("PROGRAM PENINGKATAN PERAN", res.program());
                    assertEquals("Catatan realisasi", res.keterangan());
                })
                .verifyComplete();

         verify(programRepo).save(argThat(saved -> "REKIN-PEG-2026-04362".equals(saved.kodeProgram())));
        verify(renjaOpdService, times(1)).syncRealisasiProgram(
                eq("8.01.0.00.0.00.01.0000"), eq("2026"), eq("1"),
                 eq("REKIN-PEG-2026-04362"), eq("IND-001"), eq("TGT-001"), eq("PAGU-1"),
                eq(BigDecimal.valueOf(50.0))
        );
    }

    @Test
    void updateKeteranganProgram_ShouldUseCompleteTargetIdentity() {
        var req = new KeteranganTargetRenjaProgramRequest(
                "8.01.0.00.0.00.01.0000", "198701252015051001", "8.01.03",
                "IND-001", "TGT-001", "PAGU-1", "2026", "1", "level_1",
                "Catatan baru");
        var existing = new RenjaProgramIndividu(
                1L, req.kodeOpd(), req.nip(), req.tahun(), req.levelPegawai(), req.bulan(),
                req.kodeProgram(), req.kodeIndikator(), req.kodeTarget(), req.kodePagu(),
                BigDecimal.ONE, "NAIK", "", "", null, null, null, null, null, null);
        var saved = existing.withKeterangan(req.keterangan());

        when(programRepo.findAllByKodeOpdAndNipAndTahunAndLevelPegawaiAndBulanAndKodeProgramAndKodeIndikatorAndKodeTargetAndKodePagu(
                req.kodeOpd(), req.nip(), req.tahun(), req.levelPegawai(), req.bulan(),
                req.kodeProgram(), req.kodeIndikator(), req.kodeTarget(), req.kodePagu()))
                .thenReturn(Flux.just(existing));
        when(programRepo.save(existing.withKeterangan(req.keterangan()))).thenReturn(Mono.just(saved));

        StepVerifier.create(renjaIndividuService.updateKeteranganProgram(req))
                .expectNext(saved)
                .verifyComplete();

        verify(programRepo).save(existing.withKeterangan(req.keterangan()));
    }

    @Test
    void updateKeteranganProgram_ShouldCreateTargetWithoutRealisasi() {
        var req = new KeteranganTargetRenjaProgramRequest(
                "OPD", "NIP", "PROGRAM", "INDIKATOR", "TARGET", "PAGU",
                "2026", "1", "level_1", "Catatan awal");
        var created = new RenjaProgramIndividu(
                1L, req.kodeOpd(), req.nip(), req.tahun(), req.levelPegawai(), req.bulan(),
                req.kodeProgram(), req.kodeIndikator(), req.kodeTarget(), req.kodePagu(),
                null, null, "", "", null, null, req.keterangan(), null, null, null, null);

        when(programRepo.findAllByKodeOpdAndNipAndTahunAndLevelPegawaiAndBulanAndKodeProgramAndKodeIndikatorAndKodeTargetAndKodePagu(
                req.kodeOpd(), req.nip(), req.tahun(), req.levelPegawai(), req.bulan(),
                req.kodeProgram(), req.kodeIndikator(), req.kodeTarget(), req.kodePagu()))
                .thenReturn(Flux.empty());
        when(programRepo.save(any(RenjaProgramIndividu.class))).thenReturn(Mono.just(created));

        StepVerifier.create(renjaIndividuService.updateKeteranganProgram(req))
                .expectNext(created)
                .verifyComplete();

        var captor = org.mockito.ArgumentCaptor.forClass(RenjaProgramIndividu.class);
        verify(programRepo).save(captor.capture());
        var saved = captor.getValue();
        assertNull(saved.realisasi());
        assertNull(saved.jenisRealisasi());
        assertEquals("", saved.faktorPenunjang());
        assertEquals("", saved.faktorPenghambat());
        assertEquals(req.keterangan(), saved.keterangan());
    }

    @Test
    void updateKeteranganProgram_ShouldReturnConflictWhenCompleteIdentityIsDuplicated() {
        var req = new KeteranganTargetRenjaProgramRequest(
                "OPD", "NIP", "PROGRAM", "INDIKATOR", "TARGET", "PAGU",
                "2026", "1", "level_1", "Catatan");
        var first = new RenjaProgramIndividu(
                1L, "OPD", "NIP", "2026", "level_1", "1", "PROGRAM", "INDIKATOR",
                "TARGET", "PAGU", BigDecimal.ONE, "NAIK", "", "", null, null, null, null, null, null);
        var second = new RenjaProgramIndividu(
                2L, "OPD", "NIP", "2026", "level_1", "1", "PROGRAM", "INDIKATOR",
                "TARGET", "PAGU", BigDecimal.ONE, "NAIK", "", "", null, null, null, null, null, null);

        when(programRepo.findAllByKodeOpdAndNipAndTahunAndLevelPegawaiAndBulanAndKodeProgramAndKodeIndikatorAndKodeTargetAndKodePagu(
                anyString(), anyString(), anyString(), anyString(), anyString(),
                anyString(), anyString(), anyString(), anyString()))
                .thenReturn(Flux.just(first, second));

        StepVerifier.create(renjaIndividuService.updateKeteranganProgram(req))
                .expectErrorMatches(error -> error instanceof ResponseStatusException
                        && ((ResponseStatusException) error).getStatusCode() == HttpStatus.CONFLICT)
                .verify();

        verify(programRepo, never()).save(any());
    }

    @Test
    void submitKegiatan_ShouldSyncToRenjaOpd() {
        var req = new cc.kertaskerja.realisasi_individu_service.renja.web.kegiatan.RenjaIndividuKegiatanRequest(
                "8.01.0.00.0.00.01.0000", "2026", "level_1", "1", "198701252015051001",
                "8.01.03.2.01", "IND-002", "TGT-002", "PAGU-2",
                75.0, JenisRealisasi.NAIK, "bukti.pdf", "keterangan"
        );

        when(penetapanClient.fetchRenjaIndividu("198701252015051001", "8.01.0.00.0.00.01.0000", 2026, "level_1"))
                .thenReturn(Mono.empty());

        when(kegiatanRepo.findByKodeOpdAndKodeKegiatanAndKodeIndikatorAndKodeTargetAndTahunAndBulan(
                "8.01.0.00.0.00.01.0000", "8.01.03.2.01", "IND-002", "TGT-002", "2026", "1"))
                .thenReturn(Mono.empty());

        var savedKeg = new cc.kertaskerja.realisasi_individu_service.renja.domain.kegiatan.RenjaKegiatanIndividu(
                1L, "8.01.0.00.0.00.01.0000", "198701252015051001", "2026", "level_1", "1",
                "8.01.03.2.01", "IND-002", "TGT-002", "PAGU-2",
                BigDecimal.valueOf(75.0), "NAIK",
                "", "", "bukti.pdf", "keterangan",
                null, null, null, null
        );
        when(kegiatanRepo.save(any())).thenReturn(Mono.just(savedKeg));
        when(renjaOpdService.syncRealisasiKegiatan(any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(Mono.empty());

        StepVerifier.create(renjaIndividuService.submitKegiatan(req))
                .assertNext(res -> {
                    assertEquals(75.0, res.realisasiTarget());
                })
                .verifyComplete();

        verify(renjaOpdService, times(1)).syncRealisasiKegiatan(
                eq("8.01.0.00.0.00.01.0000"), eq("2026"), eq("1"),
                eq("8.01.03.2.01"), eq("IND-002"), eq("TGT-002"), eq("PAGU-2"),
                eq(BigDecimal.valueOf(75.0))
        );
    }

    @Test
    void submitSubKegiatan_ShouldSyncToRenjaOpd() {
        var req = new cc.kertaskerja.realisasi_individu_service.renja.web.subkegiatan.RenjaIndividuSubKegiatanRequest(
                "8.01.0.00.0.00.01.0000", "2026", "level_1", "1", "198701252015051001",
                "8.01.03.2.01.0003", "IND-003", "TGT-003", "PAGU-3",
                80.0, 5000000.0, JenisRealisasi.NAIK, "bukti.pdf", "keterangan"
        );

        when(penetapanClient.fetchRenjaIndividu("198701252015051001", "8.01.0.00.0.00.01.0000", 2026, "level_1"))
                .thenReturn(Mono.empty());

        when(subKegiatanRepo.findByKodeOpdAndKodeSubKegiatanAndKodeIndikatorAndKodeTargetAndTahunAndBulan(
                "8.01.0.00.0.00.01.0000", "8.01.03.2.01.0003", "IND-003", "TGT-003", "2026", "1"))
                .thenReturn(Mono.empty());

        var savedSub = new cc.kertaskerja.realisasi_individu_service.renja.domain.subkegiatan.RenjaSubKegiatanIndividu(
                1L, "8.01.0.00.0.00.01.0000", "198701252015051001", "2026", "level_1", "1",
                "8.01.03.2.01.0003", "IND-003", "TGT-003", "PAGU-3",
                BigDecimal.valueOf(80.0), BigDecimal.valueOf(5000000.0), "NAIK",
                "", "", "bukti.pdf", "keterangan",
                null, null, null, null
        );
        when(subKegiatanRepo.save(any())).thenReturn(Mono.just(savedSub));
        when(renjaOpdService.syncRealisasiSubKegiatan(any(), any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(Mono.empty());

        StepVerifier.create(renjaIndividuService.submitSubKegiatan(req))
                .assertNext(res -> {
                    assertEquals(80.0, res.realisasiTarget());
                    assertEquals(5000000.0, res.realisasiPagu());
                })
                .verifyComplete();

        verify(renjaOpdService, times(1)).syncRealisasiSubKegiatan(
                eq("8.01.0.00.0.00.01.0000"), eq("2026"), eq("1"),
                eq("8.01.03.2.01.0003"), eq("IND-003"), eq("TGT-003"), eq("PAGU-3"),
                eq(BigDecimal.valueOf(80.0)), eq(BigDecimal.valueOf(5000000.0))
        );
    }
}
