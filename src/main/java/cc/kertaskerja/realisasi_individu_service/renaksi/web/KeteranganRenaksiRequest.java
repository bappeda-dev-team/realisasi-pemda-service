package cc.kertaskerja.realisasi_individu_service.renaksi.web;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

@Schema(name = "KeteranganRenaksiRequest", description = "Payload untuk memperbarui keterangan realisasi renaksi individu")
public record KeteranganRenaksiRequest(
        @NotNull(message = "Kode OPD tidak boleh kosong")
        @NotEmpty(message = "Kode OPD tidak boleh kosong")
        String kodeOpd,

        @NotNull(message = "NIP tidak boleh kosong")
        @NotEmpty(message = "NIP tidak boleh kosong")
        String nip,

        @NotNull(message = "Tahun tidak boleh kosong")
        @NotEmpty(message = "Tahun tidak boleh kosong")
        String tahun,

        @NotNull(message = "Bulan tidak boleh kosong")
        @NotEmpty(message = "Bulan tidak boleh kosong")
        String bulan,

        @NotNull(message = "Level pegawai tidak boleh kosong")
        @NotEmpty(message = "Level pegawai tidak boleh kosong")
        String levelPegawai,

        @NotNull(message = "Kode rekin tidak boleh kosong")
        @NotEmpty(message = "Kode rekin tidak boleh kosong")
        String kodeRekin,

        @NotNull(message = "Kode renaksi tidak boleh kosong")
        @NotEmpty(message = "Kode renaksi tidak boleh kosong")
        String kodeRenaksi,

        @NotNull(message = "Kode pelaksanaan tidak boleh kosong")
        @NotEmpty(message = "Kode pelaksanaan tidak boleh kosong")
        String kodePelaksanaan,

        @Schema(description = "Keterangan realisasi renaksi individu", example = "Realisasi telah diverifikasi")
        String keterangan
) {}
