package cc.kertaskerja.realisasi_pemda_service.iku.domain;

import cc.kertaskerja.realisasi.domain.JenisRealisasi;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IkuServiceTests {
    @Test
    void buildIkuTujuan_shouldPreserveKeterangan() {
        Iku iku = IkuService.buildIkuTujuan(
                "IND-1", "Indikator", "TAR-1", "100", 80.0, "%", "80", "2026",
                "Faktor penunjang", "Faktor penghambat", JenisRealisasi.NAIK,
                "Rumus", "BPS", "1", "Catatan tujuan");

        assertEquals("Catatan tujuan", iku.keterangan());
    }

    @Test
    void buildIkuSasaran_shouldPreserveKeterangan() {
        Iku iku = IkuService.buildIkuSasaran(
                "IND-1", "Indikator", "TAR-1", "100", 80.0, "%", "80", "2026",
                "Faktor penunjang", "Faktor penghambat", JenisRealisasi.NAIK,
                "Rumus", "BPS", "1", "Catatan sasaran");

        assertEquals("Catatan sasaran", iku.keterangan());
    }
}
