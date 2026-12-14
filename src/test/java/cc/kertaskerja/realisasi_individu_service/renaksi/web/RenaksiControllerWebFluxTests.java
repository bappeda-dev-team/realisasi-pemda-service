package cc.kertaskerja.realisasi_individu_service.renaksi.web;

import cc.kertaskerja.realisasi_individu_service.renaksi.domain.RenaksiService;
import cc.kertaskerja.realisasi_individu_service.renaksi.domain.RenaksiIndividu;
import cc.kertaskerja.realisasi.domain.JenisRealisasi;
import cc.kertaskerja.realisasi_individu_service.rekin.web.PenetapanRekinIndividuResponse;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.csrf;

@WebFluxTest(RenaksiController.class)
public class RenaksiControllerWebFluxTests {
    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private RenaksiService renaksiService;

    @Test
    void whenSearchRealisasi_thenReturnsPenetapanResponse() {
        String nip = "198012312005011001";
        String kodeOpd = "4.01.01.";
        String tahun = "2026";
        String levelPegawai = "level_1";
        String bulan = "1";
        int tahunInt = 2026;

        PenetapanRekinIndividuResponse response = new PenetapanRekinIndividuResponse(
                nip, null, kodeOpd, tahunInt, levelPegawai, Integer.parseInt(bulan), List.of()
        );

        when(renaksiService.searchRealisasi(kodeOpd, tahun, levelPegawai, bulan, "LEVEL_1", nip))
                .thenReturn(Mono.just(response));

        webTestClient
                .mutateWith(csrf())
                .mutateWith(SecurityMockServerConfigurers.mockJwt()
                        .authorities(new SimpleGrantedAuthority("ROLE_ADMIN_OPD")))
                .get()
                .uri("/renaksi_individu/kodeOpd/{kodeOpd}/tahun/{tahun}/levelPegawai/{levelPegawai}/bulan/{bulan}/levelRole/{levelRole}/nip/{nip}", kodeOpd, tahun, levelPegawai, bulan, "LEVEL_1", nip)
                .exchange()
                .expectStatus().isOk()
                .expectBody(PenetapanRekinIndividuResponse.class)
                .consumeWith(responseResult -> {
                    var body = responseResult.getResponseBody();
                    Assertions.assertNotNull(body);
                    Assertions.assertEquals(nip, body.pegawaiId());
                    Assertions.assertEquals(kodeOpd, body.kodeOpd());
                    Assertions.assertEquals(tahunInt, body.tahunAktif());
                    Assertions.assertEquals(Integer.parseInt(bulan), body.bulan());
        });
    }

    @Test
    void whenGetPenetapanByNip_thenUsesPathLevelPegawaiAndQueryBulan() {
        String nip = "197406262007012029";
        String kodeOpd = "8.01.0.00.0.00.01.0000";
        String tahun = "2026";
        String levelPegawai = "level_2";
        String bulan = "1";
        PenetapanRekinIndividuResponse response = new PenetapanRekinIndividuResponse(
                nip, null, kodeOpd, 2026, levelPegawai, 1, List.of()
        );

        when(renaksiService.getPenetapanByNip(nip, kodeOpd, 2026, bulan, levelPegawai))
                .thenReturn(Mono.just(response));

        webTestClient
                .mutateWith(csrf())
                .mutateWith(SecurityMockServerConfigurers.mockJwt()
                        .authorities(new SimpleGrantedAuthority("ROLE_LEVEL_2")))
                .get()
                .uri("/renaksi_individu/nip/{nip}/kodeOpd/{kodeOpd}/tahun/{tahun}/levelPegawai/{levelPegawai}/penetapan/renaksi_individu?bulan={bulan}",
                        nip, kodeOpd, tahun, levelPegawai, bulan)
                .exchange()
                .expectStatus().isOk()
                .expectBody(PenetapanRekinIndividuResponse.class)
                .consumeWith(result -> Assertions.assertEquals(levelPegawai,
                        result.getResponseBody().level_pegawai()));

        verify(renaksiService).getPenetapanByNip(nip, kodeOpd, 2026, bulan, levelPegawai);
    }

    @Test
    void whenUpdateKeterangan_thenReturnsUpdatedRenaksi() {
        RenaksiIndividu response = RenaksiIndividu.of(
                "4.01.01.", "198012312005011001", "REKIN-001", "RENAKSI-001",
                "PEL-001", null, "2026", "1", "level_1", null,
                cc.kertaskerja.realisasi_individu_service.renaksi.domain.RenaksiStatus.UNCHECKED,
                JenisRealisasi.NAIK, "", "", null, null, "Keterangan baru");

        when(renaksiService.updateKeterangan(org.mockito.ArgumentMatchers.any(KeteranganRenaksiRequest.class)))
                .thenReturn(Mono.just(response));

        webTestClient
                .mutateWith(csrf())
                .mutateWith(SecurityMockServerConfigurers.mockJwt()
                        .authorities(new SimpleGrantedAuthority("ROLE_LEVEL_1")))
                .post()
                .uri("/renaksi_individu/keterangan")
                .bodyValue("""
                        {
                          "kodeOpd": "4.01.01.",
                          "nip": "198012312005011001",
                          "tahun": "2026",
                          "bulan": "1",
                          "levelPegawai": "level_1",
                          "kodeRekin": "REKIN-001",
                          "kodeRenaksi": "RENAKSI-001",
                          "kodePelaksanaan": "PEL-001",
                          "keterangan": "Keterangan baru"
                        }
                        """)
                .header("Content-Type", "application/json")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.keterangan").isEqualTo("Keterangan baru");
    }
}
