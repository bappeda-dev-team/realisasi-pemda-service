package cc.kertaskerja.realisasi_individu_service.renaksi.web;

import cc.kertaskerja.realisasi.domain.JenisRealisasi;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

@Schema(name = "RenaksiIndividuRequest", description = "Payload untuk membuat/memperbarui realisasi target renaksi individu")
public record RenaksiIndividuRequest(

        @NotNull(message = "Kode OPD tidak boleh kosong")
        @NotEmpty(message = "Kode OPD tidak boleh kosong")
        @Schema(description = "Kode OPD", example = "1.01.0.00.0.00.01.0000")
        String kodeOpd,

        @NotNull(message = "NIP tidak boleh kosong")
        @NotEmpty(message = "NIP tidak boleh kosong")
        @Schema(description = "NIP pelaksana", example = "198012312005011001")
        String nip,

        @NotNull(message = "Kode rekin tidak boleh kosong")
        @NotEmpty(message = "Kode rekin tidak boleh kosong")
        @Schema(description = "Kode rekin", example = "REKIN-PEG-2026-33475")
        String kodeRekin,

        @NotNull(message = "Kode renaksi tidak boleh kosong")
        @NotEmpty(message = "Kode renaksi tidak boleh kosong")
        @Schema(description = "Kode renaksi", example = "RENAKSI-2026-001")
        String kodeRenaksi,



        @NotNull(message = "Kode pelaksanaan tidak boleh kosong")
        @NotEmpty(message = "Kode pelaksanaan tidak boleh kosong")
        @Schema(description = "Kode pelaksanaan renaksi", example = "PEL-2026-001")
        String kodePelaksanaan,

        @PositiveOrZero(message = "Realisasi tidak boleh negatif")
        @Schema(description = "Nilai realisasi aktual", example = "75.5", minimum = "0")
        BigDecimal realisasi,

        @NotNull(message = "Tahun harus terdefinisi")
        @NotEmpty(message = "Tahun tidak boleh kosong")
        @Schema(description = "Tahun realisasi", example = "2026")
        String tahun,

        @Schema(description = "Level Pegawai realisasi", example = "level_1")
        String levelPegawai,

        @Schema(description = "Level role untuk mengambil penetapan", example = "LEVEL_3", allowableValues = {"LEVEL_1", "LEVEL_2", "LEVEL_3", "LEVEL_4"})
        String levelRole,

        @NotNull(message = "Bulan harus terdefinisi")
        @NotEmpty(message = "Bulan tidak boleh kosong")
        @Schema(description = "Bulan realisasi", example = "1")
        String bulan,


        @NotEmpty(message = "Satuan tidak boleh kosong")
        @Schema(description = "Satuan target/realisasi", example = "%")
        String satuan,

        @Schema(description = "Jenis perhitungan capaian", example = "NAIK", allowableValues = {"NAIK", "TURUN"})
        JenisRealisasi jenisRealisasi,

        @Schema(description = "URL bukti pendukung realisasi", example = "https://example.com/bukti.pdf")
        String buktiPendukung,

        @Schema(description = "Keterangan dari bukti pendukung", example = "Dokumen pendukung")
        String keteranganBuktiPendukung,

        @Schema(description = "Keterangan realisasi renaksi", example = "Realisasi telah diverifikasi")
        String keterangan
) {

    /**
     * Menjaga kompatibilitas pemanggil lama sebelum field levelRole ditambahkan.
     */
    public RenaksiIndividuRequest(
            String kodeOpd,
            String nip,
            String kodeRekin,
            String kodeRenaksi,
            String kodePelaksanaan,
            BigDecimal realisasi,
            String tahun,
            String levelPegawai,
            String bulan,
            String satuan,
            JenisRealisasi jenisRealisasi,
            String buktiPendukung,
            String keteranganBuktiPendukung) {
        this(kodeOpd, nip, kodeRekin, kodeRenaksi, kodePelaksanaan,
                realisasi, tahun, levelPegawai, null, bulan, satuan, jenisRealisasi,
                buktiPendukung, keteranganBuktiPendukung, null);
    }
}
