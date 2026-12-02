package cc.kertaskerja.realisasi.domain;

public enum JenisRealisasi {
    NAIK,
    TURUN;

    public static JenisRealisasi defaultIfNull(JenisRealisasi jenisRealisasi) {
        return jenisRealisasi != null ? jenisRealisasi : NAIK;
    }
}
