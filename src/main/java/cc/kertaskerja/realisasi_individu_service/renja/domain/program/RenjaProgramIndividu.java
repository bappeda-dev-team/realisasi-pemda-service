package cc.kertaskerja.realisasi_individu_service.renja.domain.program;

import org.springframework.data.annotation.*;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Table("realisasi_target_renja_program_individu")
public record RenjaProgramIndividu(
        @Id Long id,

        @Column("kode_opd")
        String kodeOpd,

        String nip,

        String tahun,
        
        String levelPegawai,
        
        String bulan,

        @Column("kode_program")
        String kodeProgram,

        @Column("kode_indikator")
        String kodeIndikator,

        @Column("kode_target")
        String kodeTarget,

        @Column("kode_pagu")
        String kodePagu,

        BigDecimal realisasi,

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
    public RenjaProgramIndividu(Long id, String kodeOpd, String nip, String tahun, String levelPegawai, String bulan,
                                String kodeProgram, String kodeIndikator, String kodeTarget, String kodePagu,
                                BigDecimal realisasi, String jenisRealisasi, String faktorPenunjang, String faktorPenghambat,
                                String buktiPendukung, String keteranganBuktiPendukung,
                                Instant createdDate, Instant lastModifiedDate, String createdBy, String lastModifiedBy) {
        this(id, kodeOpd, nip, tahun, levelPegawai, bulan, kodeProgram, kodeIndikator, kodeTarget, kodePagu,
                realisasi, jenisRealisasi, faktorPenunjang, faktorPenghambat, buktiPendukung, keteranganBuktiPendukung,
                null, createdDate, lastModifiedDate, createdBy, lastModifiedBy);
    }

    public RenjaProgramIndividu withFaktorPenunjang(String faktorPenunjang) {
        return new RenjaProgramIndividu(
                id, kodeOpd, nip, tahun, levelPegawai, bulan, kodeProgram, kodeIndikator, kodeTarget, kodePagu,
                realisasi, jenisRealisasi, faktorPenunjang, faktorPenghambat, buktiPendukung, keteranganBuktiPendukung, keterangan,
                createdDate, lastModifiedDate, createdBy, lastModifiedBy
        );
    }

    public RenjaProgramIndividu withFaktorPenghambat(String faktorPenghambat) {
        return new RenjaProgramIndividu(
                id, kodeOpd, nip, tahun, levelPegawai, bulan, kodeProgram, kodeIndikator, kodeTarget, kodePagu,
                realisasi, jenisRealisasi, faktorPenunjang, faktorPenghambat, buktiPendukung, keteranganBuktiPendukung, keterangan,
                createdDate, lastModifiedDate, createdBy, lastModifiedBy
        );
    }

    public RenjaProgramIndividu withKeterangan(String keterangan) {
        return new RenjaProgramIndividu(id, kodeOpd, nip, tahun, levelPegawai, bulan, kodeProgram, kodeIndikator,
                kodeTarget, kodePagu, realisasi, jenisRealisasi, faktorPenunjang, faktorPenghambat,
                buktiPendukung, keteranganBuktiPendukung, keterangan, createdDate, lastModifiedDate, createdBy, lastModifiedBy);
    }
}
