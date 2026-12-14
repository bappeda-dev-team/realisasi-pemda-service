package cc.kertaskerja.realisasi_opd_service.renja.domain;

import org.springframework.data.annotation.*;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Table("realisasi_target_renja_subkegiatan_opd")
public record RenjaSubKegiatanOpd(
        @Id Long id,

        @Column("kode_opd")
        String kodeOpd,

        String tahun,
        String bulan,

        @Column("kode_subkegiatan")
        String kodeSubkegiatan,

        @Column("kode_indikator")
        String kodeIndikator,

        @Column("kode_target")
        String kodeTarget,

        @Column("kode_pagu")
        String kodePagu,

        BigDecimal realisasi,

        @Column("realisasi_pagu")
        BigDecimal realisasiPagu,

        @Column("jenis_realisasi")
        String jenisRealisasi,

        @Column("faktor_penunjang")
        String faktorPenunjang,

        @Column("faktor_penghambat")
        String faktorPenghambat,

        @Column("bukti_pendukung")
        String buktiPendukung,

        @Column("keterangan_bukti_pendukung")
        String keteranganBuktiPendukung,

        @Column("keterangan")
        String keterangan,

        @CreatedDate Instant createdDate,
        @LastModifiedDate Instant lastModifiedDate,
        @CreatedBy String createdBy,
        @LastModifiedBy String lastModifiedBy
) {
    public RenjaSubKegiatanOpd withFaktorPenunjang(String faktorPenunjang) {
        return new RenjaSubKegiatanOpd(
                id, kodeOpd, tahun, bulan, kodeSubkegiatan, kodeIndikator, kodeTarget, kodePagu,
                realisasi, realisasiPagu, jenisRealisasi, faktorPenunjang, faktorPenghambat, buktiPendukung,
                keteranganBuktiPendukung, keterangan,
                createdDate, lastModifiedDate, createdBy, lastModifiedBy
        );
    }

    public RenjaSubKegiatanOpd withFaktorPenghambat(String faktorPenghambat) {
        return new RenjaSubKegiatanOpd(
                id, kodeOpd, tahun, bulan, kodeSubkegiatan, kodeIndikator, kodeTarget, kodePagu,
                realisasi, realisasiPagu, jenisRealisasi, faktorPenunjang, faktorPenghambat, buktiPendukung,
                keteranganBuktiPendukung, keterangan,
                createdDate, lastModifiedDate, createdBy, lastModifiedBy
        );
    }
}
