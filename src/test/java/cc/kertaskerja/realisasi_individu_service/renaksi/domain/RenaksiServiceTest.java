package cc.kertaskerja.realisasi_individu_service.renaksi.domain;

import cc.kertaskerja.integration.kepegawaian.PegawaiClient;
import cc.kertaskerja.integration.penetapan.PenetapanRenaksiOpdClient;
import cc.kertaskerja.integration.penetapan.PenetapanRekinIndividuClient;
import cc.kertaskerja.integration.penetapan.renaksi.PenetapanRenaksiOpd;
import cc.kertaskerja.integration.upload.UploadClient;
import cc.kertaskerja.realisasi.domain.JenisRealisasi;
import cc.kertaskerja.realisasi_individu_service.renaksi.web.RenaksiIndividuRequest;
import cc.kertaskerja.realisasi_individu_service.renaksi.web.KeteranganRenaksiRequest;
import cc.kertaskerja.realisasi_individu_service.renaksi.web.FaktorPenunjangRenaksiRequest;
import cc.kertaskerja.realisasi_individu_service.renaksi.web.FaktorPenghambatRenaksiRequest;
import cc.kertaskerja.realisasi_opd_service.renaksi.domain.RenaksiOpd;
import cc.kertaskerja.realisasi_opd_service.renaksi.domain.RenaksiOpdService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RenaksiServiceTest {

    private static final String KODE_OPD = "8.01.0.00.0.00.01.0000";
    private static final String NIP = "198607022010011013";
    private static final String KODE_PK = "REKIN-PEG-2026-19928";
    private static final String KODE_RENAKSI = "RENAKSI-REKIN-a1306";
    private static final String KODE_PELAKSANAAN = "PLKSN-RENAKSI-28281";
    private static final String KODE_RENCANA_AKSI_OPD = "REN-OPD-1";

    @Mock
    private RenaksiIndividuRepository renaksiIndividuRepository;
    @Mock
    private UploadClient uploadClient;
    @Mock
    private PegawaiClient pegawaiClient;
    @Mock
    private PenetapanRekinIndividuClient penetapanClient;
    @Mock
    private PenetapanRenaksiOpdClient penetapanRenaksiOpdClient;
    @Mock
    private RenaksiOpdService renaksiOpdService;

    @InjectMocks
    private RenaksiService renaksiService;

    private RenaksiIndividuRequest request() {
        return new RenaksiIndividuRequest(
                KODE_OPD, NIP, KODE_PK, KODE_RENAKSI, KODE_PELAKSANAAN,
                BigDecimal.valueOf(4), "2026", "level_1", null, "3", "%", JenisRealisasi.NAIK, null, null,
                "Catatan realisasi"
        );
    }

    private PenetapanRenaksiOpd.PenetapanRenaksiOpdRoot penetapanOpdRoot(String kodePk, String pegawaiId) {
        return new PenetapanRenaksiOpd.PenetapanRenaksiOpdRoot(
                KODE_OPD, 2026, 4, true,
                List.of(new PenetapanRenaksiOpd.RenaksiPenetapanData(
                        KODE_RENCANA_AKSI_OPD, "", "SAS-OPD-5975", kodePk,
                        "Terlaksananya Koordinasi antar Pimpinan Daerah di Kabupaten",
                        pegawaiId, "", "", 168340222L, 2026, 25, 25, 35, 15
                ))
        );
    }

    private RenaksiIndividu individuRealisasi(String kodePelaksanaan, String bulan, String levelPegawai, double nilai) {
        return RenaksiIndividu.of(
                KODE_OPD, NIP, KODE_PK, KODE_RENAKSI, kodePelaksanaan,
                BigDecimal.valueOf(nilai), "2026", bulan, levelPegawai, "%", RenaksiStatus.UNCHECKED,
                JenisRealisasi.NAIK, "", "", null, null
        );
    }

    private void mockSubmitSucceeds(String bulan) {
        // Penetapan rekin kosong -> defaultIfEmpty -> simpan realisasi individu tetap berjalan.
        when(penetapanClient.fetchRekinIndividu(NIP, KODE_OPD, 2026, "level_1")).thenReturn(Mono.empty());
        when(renaksiIndividuRepository
                .findFirstByKodeOpdAndNipAndKodeRekinAndKodeRenaksiAndKodePelaksanaanAndTahunAndLevelPegawaiAndBulan(
                        KODE_OPD, NIP, KODE_PK, KODE_RENAKSI, KODE_PELAKSANAAN, "2026", "level_1", bulan))
                .thenReturn(Mono.empty());
        when(renaksiIndividuRepository.save(any(RenaksiIndividu.class)))
                .thenAnswer(invocation -> {
                    RenaksiIndividu saved = invocation.getArgument(0);
                    return Mono.just(new RenaksiIndividu(
                            saved.id(), saved.kodeOpd(), saved.nip(), saved.kodeRekin(),
                            saved.kodeRenaksi(), saved.kodePelaksanaan(), saved.realisasi(),
                            saved.tahun(), saved.bulan(), saved.levelPegawai(), saved.satuan(), saved.status(),
                            saved.jenisRealisasi(), saved.faktorPenunjang(), saved.faktorPenghambat(),
                            saved.buktiPendukung(), saved.keteranganBuktiPendukung(), saved.keterangan(),
                            null, null, null, null));
                });
    }

    @Test
    void submitRealisasiTarget_ShouldSyncSumOfSameMonthSameLevelPegawaiToRenaksiOpd() {
        mockSubmitSucceeds("3");
        when(penetapanRenaksiOpdClient.fetchRenaksiOpd(KODE_OPD, 2026))
                .thenReturn(Mono.just(penetapanOpdRoot(KODE_PK, NIP)));
        when(renaksiIndividuRepository.findAllByKodeOpdAndNipAndKodeRekinAndTahunAndLevelPegawaiAndBulan(
                KODE_OPD, NIP, KODE_PK, "2026", "level_1", "3"))
                .thenReturn(Flux.just(
                        individuRealisasi("PLKSN-RENAKSI-28281", "3", "level_1", 4),
                        individuRealisasi("PLKSN-RENAKSI-50516", "3", "level_1", 8)
                ));
        when(renaksiOpdService.syncRealisasiFromRenaksiIndividu(any(), any(), any(), any(), any()))
                .thenReturn(Mono.just(RenaksiOpd.of(
                        KODE_OPD, "2026", "3", KODE_RENCANA_AKSI_OPD,
                        BigDecimal.valueOf(12), JenisRealisasi.NAIK, "", "")));

        StepVerifier.create(renaksiService.submitRealisasiTarget(request()))
                .assertNext(response -> {
                    assertEquals(BigDecimal.valueOf(4), response.realisasi());
                    assertEquals("Catatan realisasi", response.keterangan());
                })
                .verifyComplete();

        verify(renaksiIndividuRepository).findAllByKodeOpdAndNipAndKodeRekinAndTahunAndLevelPegawaiAndBulan(
                KODE_OPD, NIP, KODE_PK, "2026", "level_1", "3");
        verify(renaksiOpdService).syncRealisasiFromRenaksiIndividu(
                eq(KODE_OPD), eq("2026"), eq("3"), eq(KODE_RENCANA_AKSI_OPD),
                org.mockito.ArgumentMatchers.argThat(
                        nilai -> nilai != null && nilai.compareTo(BigDecimal.valueOf(12)) == 0));
    }

    @Test
    void submitRealisasiTarget_WhenNoMatchingPenetapanOpd_ShouldNotSync() {
        mockSubmitSucceeds("3");
        // kode_pk / NIP pada penetapan OPD tidak cocok.
        when(penetapanRenaksiOpdClient.fetchRenaksiOpd(KODE_OPD, 2026))
                .thenReturn(Mono.just(penetapanOpdRoot("REKIN-PEG-2026-99999", "199999999999999999")));

        StepVerifier.create(renaksiService.submitRealisasiTarget(request()))
                .assertNext(response -> assertEquals(BigDecimal.valueOf(4), response.realisasi()))
                .verifyComplete();

        verify(renaksiOpdService, never()).syncRealisasiFromRenaksiIndividu(any(), any(), any(), any(), any());
    }

    @Test
    void submitRealisasiTarget_WhenPenetapanOpdFails_ShouldStillSucceed() {
        mockSubmitSucceeds("3");
        when(penetapanRenaksiOpdClient.fetchRenaksiOpd(KODE_OPD, 2026))
                .thenReturn(Mono.error(new RuntimeException("penetapan OPD tidak tersedia")));

        StepVerifier.create(renaksiService.submitRealisasiTarget(request()))
                .assertNext(response -> assertEquals(BigDecimal.valueOf(4), response.realisasi()))
                .verifyComplete();

        verify(renaksiOpdService, never()).syncRealisasiFromRenaksiIndividu(any(), any(), any(), any(), any());
    }

    @Test
    void submitRealisasiTarget_WhenSyncFails_ShouldStillSucceed() {
        mockSubmitSucceeds("3");
        when(penetapanRenaksiOpdClient.fetchRenaksiOpd(KODE_OPD, 2026))
                .thenReturn(Mono.just(penetapanOpdRoot(KODE_PK, NIP)));
        when(renaksiIndividuRepository.findAllByKodeOpdAndNipAndKodeRekinAndTahunAndLevelPegawaiAndBulan(
                KODE_OPD, NIP, KODE_PK, "2026", "level_1", "3"))
                .thenReturn(Flux.just(individuRealisasi(KODE_PELAKSANAAN, "3", "level_1", 4)));
        when(renaksiOpdService.syncRealisasiFromRenaksiIndividu(any(), any(), any(), any(), any()))
                .thenReturn(Mono.error(new RuntimeException("gagal simpan renaksi OPD")));

        StepVerifier.create(renaksiService.submitRealisasiTarget(request()))
                .assertNext(response -> assertEquals(BigDecimal.valueOf(4), response.realisasi()))
                .verifyComplete();
    }

    @Test
    void submitRealisasiTarget_WhenNoIndividuRowInMonthLevelPegawai_ShouldSyncZero() {
        mockSubmitSucceeds("3");
        when(penetapanRenaksiOpdClient.fetchRenaksiOpd(KODE_OPD, 2026))
                .thenReturn(Mono.just(penetapanOpdRoot(KODE_PK, NIP)));
        when(renaksiIndividuRepository.findAllByKodeOpdAndNipAndKodeRekinAndTahunAndLevelPegawaiAndBulan(
                KODE_OPD, NIP, KODE_PK, "2026", "level_1", "3"))
                .thenReturn(Flux.empty());
        when(renaksiOpdService.syncRealisasiFromRenaksiIndividu(any(), any(), any(), any(), any()))
                .thenReturn(Mono.just(RenaksiOpd.of(
                        KODE_OPD, "2026", "3", KODE_RENCANA_AKSI_OPD,
                        BigDecimal.ZERO, JenisRealisasi.NAIK, "", "")));

        StepVerifier.create(renaksiService.submitRealisasiTarget(request()))
                .assertNext(response -> assertEquals(BigDecimal.valueOf(4), response.realisasi()))
                .verifyComplete();

        verify(renaksiOpdService).syncRealisasiFromRenaksiIndividu(
                eq(KODE_OPD), eq("2026"), eq("3"), eq(KODE_RENCANA_AKSI_OPD), eq(BigDecimal.ZERO));
    }

    @Test
    void submitRealisasiTarget_WhenBulanBlank_ShouldNotSync() {
        mockSubmitSucceeds(" ");
        RenaksiIndividuRequest withoutBulan = new RenaksiIndividuRequest(
                KODE_OPD, NIP, KODE_PK, KODE_RENAKSI, KODE_PELAKSANAAN,
                BigDecimal.valueOf(4), "2026", "level_1", " ", "%", JenisRealisasi.NAIK, null, null
        );

        StepVerifier.create(renaksiService.submitRealisasiTarget(withoutBulan))
                .assertNext(response -> assertEquals(BigDecimal.valueOf(4), response.realisasi()))
                .verifyComplete();

        verify(penetapanRenaksiOpdClient, never()).fetchRenaksiOpd(anyString(), org.mockito.ArgumentMatchers.anyInt());
        verify(renaksiOpdService, never()).syncRealisasiFromRenaksiIndividu(any(), any(), any(), any(), any());
    }

    @Test
    void updateKeterangan_ShouldUpdateExistingRealisasi() {
        RenaksiIndividu existing = individuRealisasi(KODE_PELAKSANAAN, "3", "level_1", 4);
        KeteranganRenaksiRequest request = new KeteranganRenaksiRequest(
                KODE_OPD, NIP, "2026", "3", "level_1",
                KODE_PK, KODE_RENAKSI, KODE_PELAKSANAAN, "Keterangan baru");

        when(renaksiIndividuRepository
                .findFirstByKodeOpdAndNipAndKodeRekinAndKodeRenaksiAndKodePelaksanaanAndTahunAndLevelPegawaiAndBulan(
                        KODE_OPD, NIP, KODE_PK, KODE_RENAKSI, KODE_PELAKSANAAN,
                        "2026", "level_1", "3"))
                .thenReturn(Mono.just(existing));
        when(renaksiIndividuRepository.save(any(RenaksiIndividu.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        StepVerifier.create(renaksiService.updateKeterangan(request))
                .assertNext(result -> {
                    assertEquals("Keterangan baru", result.keterangan());
                    assertEquals(existing.realisasi(), result.realisasi());
                })
                .verifyComplete();
    }

    @Test
    void updateKeterangan_ShouldCreateRealisasiWhenTargetDoesNotExist() {
        KeteranganRenaksiRequest request = new KeteranganRenaksiRequest(
                KODE_OPD, NIP, "2026", "3", "level_1",
                KODE_PK, KODE_RENAKSI, KODE_PELAKSANAAN, "Keterangan baru");

        when(renaksiIndividuRepository
                .findFirstByKodeOpdAndNipAndKodeRekinAndKodeRenaksiAndKodePelaksanaanAndTahunAndLevelPegawaiAndBulan(
                        KODE_OPD, NIP, KODE_PK, KODE_RENAKSI, KODE_PELAKSANAAN,
                        "2026", "level_1", "3"))
                .thenReturn(Mono.empty());
        when(renaksiIndividuRepository.save(any(RenaksiIndividu.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        StepVerifier.create(renaksiService.updateKeterangan(request))
                .assertNext(result -> {
                    assertEquals(KODE_RENAKSI, result.kodeRenaksi());
                    assertEquals("Keterangan baru", result.keterangan());
                    assertEquals(null, result.realisasi());
                    assertEquals("", result.satuan());
                })
                .verifyComplete();
    }

    @Test
    void updateFaktorPenunjang_ShouldPreserveOtherFields() {
        RenaksiIndividu existing = RenaksiIndividu.of(
                KODE_OPD, NIP, KODE_PK, KODE_RENAKSI, KODE_PELAKSANAAN,
                BigDecimal.valueOf(4), "2026", "3", "level_2", "%",
                RenaksiStatus.UNCHECKED, JenisRealisasi.NAIK,
                "faktor penunjang lama", "faktor penghambat lama",
                "bukti.pdf", "keterangan bukti", "keterangan lama");
        when(renaksiIndividuRepository
                .findFirstByKodeOpdAndNipAndKodeRekinAndKodeRenaksiAndKodePelaksanaanAndTahunAndLevelPegawaiAndBulan(
                        KODE_OPD, NIP, KODE_PK, KODE_RENAKSI, KODE_PELAKSANAAN,
                        "2026", "level_2", "3"))
                .thenReturn(Mono.just(existing));
        when(renaksiIndividuRepository.save(any(RenaksiIndividu.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        FaktorPenunjangRenaksiRequest request = new FaktorPenunjangRenaksiRequest(
                KODE_OPD, NIP, "2026", "3", "level_2", KODE_PK,
                KODE_RENAKSI, KODE_PELAKSANAAN, "faktor penunjang baru");

        StepVerifier.create(renaksiService.updateFaktorPenunjang(request))
                .assertNext(result -> {
                    assertEquals("faktor penunjang baru", result.faktorPenunjang());
                    assertEquals("faktor penghambat lama", result.faktorPenghambat());
                    assertEquals(BigDecimal.valueOf(4), result.realisasi());
                    assertEquals("keterangan lama", result.keterangan());
                    assertEquals("bukti.pdf", result.buktiPendukung());
                    assertEquals("3", result.bulan());
                    assertEquals("level_2", result.levelPegawai());
                })
                .verifyComplete();
    }

    @Test
    void updateFaktorPenghambat_ShouldPreserveOtherFields() {
        RenaksiIndividu existing = RenaksiIndividu.of(
                KODE_OPD, NIP, KODE_PK, KODE_RENAKSI, KODE_PELAKSANAAN,
                BigDecimal.valueOf(4), "2026", "3", "level_2", "%",
                RenaksiStatus.UNCHECKED, JenisRealisasi.NAIK,
                "faktor penunjang lama", "faktor penghambat lama",
                "bukti.pdf", "keterangan bukti", "keterangan lama");
        when(renaksiIndividuRepository
                .findFirstByKodeOpdAndNipAndKodeRekinAndKodeRenaksiAndKodePelaksanaanAndTahunAndLevelPegawaiAndBulan(
                        KODE_OPD, NIP, KODE_PK, KODE_RENAKSI, KODE_PELAKSANAAN,
                        "2026", "level_2", "3"))
                .thenReturn(Mono.just(existing));
        when(renaksiIndividuRepository.save(any(RenaksiIndividu.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        FaktorPenghambatRenaksiRequest request = new FaktorPenghambatRenaksiRequest(
                KODE_OPD, NIP, "2026", "3", "level_2", KODE_PK,
                KODE_RENAKSI, KODE_PELAKSANAAN, "faktor penghambat baru");

        StepVerifier.create(renaksiService.updateFaktorPenghambat(request))
                .assertNext(result -> {
                    assertEquals("faktor penunjang lama", result.faktorPenunjang());
                    assertEquals("faktor penghambat baru", result.faktorPenghambat());
                    assertEquals(BigDecimal.valueOf(4), result.realisasi());
                    assertEquals("keterangan lama", result.keterangan());
                    assertEquals("bukti.pdf", result.buktiPendukung());
                    assertEquals("3", result.bulan());
                    assertEquals("level_2", result.levelPegawai());
                })
                .verifyComplete();
    }
}
