package cc.kertaskerja.realisasi_pemda_service.tujuan.web;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

@Schema(name = "TujuanKeteranganRequest", description = "Payload untuk memperbarui keterangan realisasi tujuan pemda")
public record KeteranganRequest(
        @NotNull(message = "Kode tujuan tidak boleh kosong")
        @NotEmpty(message = "Kode tujuan tidak boleh kosong")
        String kodeTujuanPemda,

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

        @Schema(description = "Keterangan realisasi tujuan pemda", example = "Realisasi telah diverifikasi")
        String keterangan
) {}
