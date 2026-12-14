package cc.kertaskerja.realisasi_individu_service.renja.web.kegiatan;

public record RenjaIndividuKegiatanResponse(
        Long id,
        String kodeOpd,
        String tahun,
        String bulan,
        String nip,
        String kodeKegiatan,
        String kegiatan,
        String kodeIndikator,
        String indikator,
        String kodeTarget,
        String kodePagu,
        Double pagu,
        Double target,
        Double realisasiTarget,
        String jenisRealisasi,
        Double capaianTarget,
        String keteranganCapaianTarget,
        String faktorPenunjang,
        String faktorPenghambat,
        String buktiPendukung,
        String keterangan,
        String createdBy,
        String lastModifiedBy
) {
    public RenjaIndividuKegiatanResponse(Long id, String kodeOpd, String tahun, String bulan, String nip,
                                         String kodeKegiatan, String kegiatan, String kodeIndikator, String indikator,
                                         String kodeTarget, String kodePagu, Double pagu, Double target,
                                         Double realisasiTarget, String jenisRealisasi, Double capaianTarget,
                                         String keteranganCapaianTarget, String faktorPenunjang,
                                         String faktorPenghambat, String buktiPendukung,
                                         String createdBy, String lastModifiedBy) {
        this(id, kodeOpd, tahun, bulan, nip, kodeKegiatan, kegiatan, kodeIndikator, indikator, kodeTarget,
                kodePagu, pagu, target, realisasiTarget, jenisRealisasi, capaianTarget,
                keteranganCapaianTarget, faktorPenunjang, faktorPenghambat, buktiPendukung, null,
                createdBy, lastModifiedBy);
    }
}
