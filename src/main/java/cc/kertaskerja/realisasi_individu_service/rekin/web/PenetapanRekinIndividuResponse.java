package cc.kertaskerja.realisasi_individu_service.rekin.web;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record PenetapanRekinIndividuResponse(
        @JsonProperty("pegawai_id") String pegawaiId,
        String nama,
        @JsonProperty("kode_opd") String kodeOpd,
        @JsonProperty("tahun_aktif") Integer tahunAktif,
        String level_pegawai,
        Integer bulan,
        List<RekinPenetapanResponse> rekins
) {
    public record RekinPenetapanResponse(
            Long id,
            @JsonProperty("kode_sasaran_opd") String kodeSasaranOpd,
            @JsonProperty("kode_pk") String kodePk,
            String rekin,
            @JsonProperty("anggaran_pk") Long anggaranPk,
            Integer versi,
            @JsonProperty("indikator_pk") List<IndikatorPenetapanResponse> indikatorPk,
            List<RenaksiPenetapanResponse> renaksis
    ) {}

    public record RenaksiPenetapanResponse(
            Long id,
            @JsonProperty("urutan_renaksi") Integer urutanRenaksi,
            @JsonProperty("kode_renaksi") String kodeRenaksi,
            @JsonProperty("nama_renaksi") String namaRenaksi,
            @JsonProperty("anggaran_renaksi") Long anggaranRenaksi,
            List<PelaksanaanPenetapanResponse> pelaksanaans
    ) {}

    public record PelaksanaanPenetapanResponse(
            Long id,
            @JsonProperty("kode_pelaksanaan") String kodePelaksanaan,
            @JsonProperty("bulan_pelaksanaan") Integer bulanPelaksanaan,
            @JsonProperty("bobot_pelaksanaan") Integer bobotPelaksanaan,
            Double realisasi,
            Double capaian,
            @JsonProperty("keterangan_capaian") String keteranganCapaian,
            @JsonProperty("faktor_penunjang") String faktorPenunjang,
            @JsonProperty("faktor_penghambat") String faktorPenghambat,
            @JsonProperty("bukti_pendukung") String buktiPendukung,
            @JsonProperty("keterangan_bukti_pendukung") String keteranganBuktiPendukung,
            @JsonProperty("keterangan") String keterangan,
            @JsonProperty("jenis_realisasi") String jenisRealisasi
    ) {
        public PelaksanaanPenetapanResponse(
                Long id, String kodePelaksanaan, Integer bulanPelaksanaan, Integer bobotPelaksanaan,
                Double realisasi, Double capaian, String keteranganCapaian,
                String faktorPenunjang, String faktorPenghambat, String buktiPendukung,
                String keteranganBuktiPendukung, String jenisRealisasi
        ) {
            this(id, kodePelaksanaan, bulanPelaksanaan, bobotPelaksanaan, realisasi, capaian,
                    keteranganCapaian, faktorPenunjang, faktorPenghambat, buktiPendukung,
                    keteranganBuktiPendukung, null, jenisRealisasi);
        }
    }

    public record IndikatorPenetapanResponse(
            Long id,
            @JsonProperty("kode_indikator_pk") String kodeIndikatorPk,
            @JsonProperty("nama_indikator_pk") String namaIndikatorPk,
            @JsonProperty("target_pk") List<TargetPenetapanResponse> targetPk
    ) {}

    public record TargetPenetapanResponse(
            Long id,
            @JsonProperty("kode_target_pk") String kodeTargetPk,
            Integer tahun,
            Double target,
            String satuan,
            Double realisasi,
            Double capaian,
            @JsonProperty("keterangan_capaian") String keteranganCapaian,
            @JsonProperty("faktor_penunjang") String faktorPenunjang,
            @JsonProperty("faktor_penghambat") String faktorPenghambat,
            @JsonProperty("bukti_pendukung") String buktiPendukung,
            @JsonProperty("keterangan_bukti_pendukung") String keteranganBuktiPendukung,
            @JsonProperty("keterangan") String keterangan,
            @JsonProperty("jenis_realisasi") String jenisRealisasi
    ) {
        public TargetPenetapanResponse(
                Long id, String kodeTargetPk, Integer tahun, Double target, String satuan,
                Double realisasi, Double capaian, String keteranganCapaian,
                String faktorPenunjang, String faktorPenghambat, String buktiPendukung,
                String keteranganBuktiPendukung, String jenisRealisasi
        ) {
            this(id, kodeTargetPk, tahun, target, satuan, realisasi, capaian, keteranganCapaian,
                    faktorPenunjang, faktorPenghambat, buktiPendukung, keteranganBuktiPendukung,
                    null, jenisRealisasi);
        }
    }
}
