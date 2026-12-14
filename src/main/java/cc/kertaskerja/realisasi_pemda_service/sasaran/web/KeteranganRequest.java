package cc.kertaskerja.realisasi_pemda_service.sasaran.web;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

@Schema(name = "SasaranKeteranganRequest", description = "Payload untuk memperbarui keterangan realisasi sasaran pemda")
public record KeteranganRequest(
        @NotNull(message = "Kode sasaran tidak boleh kosong")
        @NotEmpty(message = "Kode sasaran tidak boleh kosong")
        String kodeSasaranPemda,

        @NotNull(message = "Kode indikator tidak boleh kosong")
        @NotEmpty(message = "Kode indikator tidak boleh kosong")
        String kodeIndikator,

        @NotNull(message = "Kode target tidak boleh kosong")
        @NotEmpty(message = "Kode target tidak boleh kosong")
        String kodeTarget,

        @NotNull(message = "Tahun tidak boleh kosong")
        @NotEmpty(message = "Tahun tidak boleh kosong")
        String tahun,

        @NotNull(message = "Bulan tidak boleh kosong")
        @NotEmpty(message = "Bulan tidak boleh kosong")
        String bulan,

        @Schema(description = "Keterangan realisasi sasaran pemda", example = "Realisasi telah diverifikasi")
        String keterangan
) {}
