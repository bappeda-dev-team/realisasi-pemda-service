package cc.kertaskerja.realisasi_individu_service.renja.web.subkegiatan;

import cc.kertaskerja.realisasi.domain.JenisRealisasi;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

@Schema(name = "RenjaIndividuSubKegiatanRequest", description = "Payload untuk membuat/memperbarui realisasi renja individu tingkat SUBKEGIATAN")
public record RenjaIndividuSubKegiatanRequest(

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

        @NotNull(message = "Kode subkegiatan tidak boleh kosong") @NotEmpty(message = "Kode subkegiatan tidak boleh kosong")
        @Schema(description = "Kode subkegiatan", example = "5.01.02.001.001")
        String kodeSubKegiatan,

        @NotNull(message = "Kode indikator tidak boleh kosong") @NotEmpty(message = "Kode indikator tidak boleh kosong")
        @Schema(description = "Kode indikator subkegiatan", example = "IND-RENJA-PENETAPAN-5.01.02.001.001-5.01.5.05.0.00.01.0000-2026-001")
        String kodeIndikator,

        @NotNull(message = "Kode target tidak boleh kosong") @NotEmpty(message = "Kode target tidak boleh kosong")
        @Schema(description = "Kode target subkegiatan", example = "TGT-TRG-PENETAPAN-89457")
        String kodeTarget,

        @Schema(description = "Kode pagu", example = "PAGU-001")
        String kodePagu,

        @PositiveOrZero(message = "Realisasi target tidak boleh negatif")
        @JsonProperty("realisasi_target")
        @Schema(description = "Nilai realisasi target", example = "70", minimum = "0")
        Double realisasiTarget,

        @PositiveOrZero(message = "Realisasi pagu tidak boleh negatif")
        @JsonProperty("realisasi_pagu")
        @Schema(description = "Nilai realisasi pagu", example = "10000000", minimum = "0")
        Double realisasiPagu,

        @Schema(description = "Jenis perhitungan capaian", example = "NAIK", allowableValues = {"NAIK", "TURUN"})
        JenisRealisasi jenisRealisasi,

        @Schema(description = "URL bukti pendukung realisasi", example = "https://example.com/bukti.pdf")
        String buktiPendukung,

        @Schema(description = "Keterangan dari bukti pendukung", example = "Dokumen pendukung")
        String keteranganBuktiPendukung,

        @Schema(description = "Keterangan realisasi renja", example = "Realisasi telah diverifikasi")
        String keterangan
) {
    public RenjaIndividuSubKegiatanRequest(String kodeOpd, String tahun, String levelPegawai, String bulan, String nip,
                                           String kodeSubKegiatan, String kodeIndikator, String kodeTarget, String kodePagu,
                                           Double realisasiTarget, Double realisasiPagu, JenisRealisasi jenisRealisasi,
                                           String buktiPendukung, String keteranganBuktiPendukung) {
        this(kodeOpd, tahun, levelPegawai, bulan, nip, kodeSubKegiatan, kodeIndikator, kodeTarget, kodePagu,
                realisasiTarget, realisasiPagu, jenisRealisasi, buktiPendukung, keteranganBuktiPendukung, null);
    }
}
