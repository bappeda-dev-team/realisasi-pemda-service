package cc.kertaskerja.realisasi_individu_service.renja.web.kegiatan;

import cc.kertaskerja.realisasi.domain.JenisRealisasi;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

@Schema(name = "RenjaIndividuKegiatanRequest", description = "Payload untuk membuat/memperbarui realisasi renja individu tingkat KEGIATAN")
public record RenjaIndividuKegiatanRequest(

        @NotNull(message = "Kode OPD tidak boleh kosong") @NotEmpty(message = "Kode OPD tidak boleh kosong")
        @Schema(description = "Kode OPD", example = "5.01.5.05.0.00.01.0000")
        String kodeOpd,

        @NotNull(message = "Tahun harus terdefinisi") @NotEmpty(message = "Tahun tidak boleh kosong")
        @Schema(description = "Tahun realisasi", example = "2026")
        String tahun,

        @Schema(description = "Level Pegawai realisasi", example = "level_1")
        String levelPegawai,

        @NotNull(message = "Bulan harus terdefinisi") @NotEmpty(message = "Bulan tidak boleh kosong")
        @Schema(description = "Bulan realisasi", example = "1")
        String bulan,

        @NotNull(message = "NIP tidak boleh kosong") @NotEmpty(message = "NIP tidak boleh kosong")
        @Schema(description = "NIP pelaksana", example = "198001012010011000")
        String nip,

        @NotNull(message = "Kode kegiatan tidak boleh kosong") @NotEmpty(message = "Kode kegiatan tidak boleh kosong")
        @Schema(description = "Kode kegiatan", example = "5.01.02.001")
        String kodeKegiatan,

        @NotNull(message = "Kode indikator tidak boleh kosong") @NotEmpty(message = "Kode indikator tidak boleh kosong")
        @Schema(description = "Kode indikator kegiatan", example = "IND-RENJA-PENETAPAN-5.01.02.001-5.01.5.05.0.00.01.0000-2026-001")
        String kodeIndikator,

        @NotNull(message = "Kode target tidak boleh kosong") @NotEmpty(message = "Kode target tidak boleh kosong")
        @Schema(description = "Kode target kegiatan", example = "TGT-TRG-PENETAPAN-89456")
        String kodeTarget,

        @Schema(description = "Kode pagu", example = "PAGU-001")
        String kodePagu,

        @PositiveOrZero(message = "Realisasi tidak boleh negatif")
        @Schema(description = "Nilai realisasi aktual", example = "70", minimum = "0")
        Double realisasi,

        @Schema(description = "Jenis perhitungan capaian", example = "NAIK", allowableValues = {"NAIK", "TURUN"})
        JenisRealisasi jenisRealisasi,

        @Schema(description = "URL bukti pendukung realisasi", example = "https://example.com/bukti.pdf")
        String buktiPendukung,

        @Schema(description = "Keterangan dari bukti pendukung", example = "Dokumen pendukung")
        String keteranganBuktiPendukung,

        @Schema(description = "Keterangan realisasi renja", example = "Realisasi telah diverifikasi")
        String keterangan
) {
    public RenjaIndividuKegiatanRequest(String kodeOpd, String tahun, String levelPegawai, String bulan, String nip,
                                        String kodeKegiatan, String kodeIndikator, String kodeTarget, String kodePagu,
                                        Double realisasi, JenisRealisasi jenisRealisasi, String buktiPendukung,
                                        String keteranganBuktiPendukung) {
        this(kodeOpd, tahun, levelPegawai, bulan, nip, kodeKegiatan, kodeIndikator, kodeTarget, kodePagu,
                realisasi, jenisRealisasi, buktiPendukung, keteranganBuktiPendukung, null);
    }
}
