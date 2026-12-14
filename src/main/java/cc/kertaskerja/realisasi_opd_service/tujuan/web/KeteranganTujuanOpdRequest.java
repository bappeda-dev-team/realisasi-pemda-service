package cc.kertaskerja.realisasi_opd_service.tujuan.web;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

@Schema(name = "KeteranganTujuanOpdRequest", description = "Payload untuk memperbarui keterangan realisasi tujuan OPD")
public record KeteranganTujuanOpdRequest(
        @NotNull(message = "Kode OPD tidak boleh kosong")
        @NotEmpty(message = "Kode OPD tidak boleh kosong")
        String kodeOpd,

        @NotNull(message = "Kode tujuan OPD tidak boleh kosong")
        @NotEmpty(message = "Kode tujuan OPD tidak boleh kosong")
        String kodeTujuanOpd,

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

        @Schema(description = "Keterangan realisasi tujuan OPD", example = "Realisasi telah diverifikasi")
        String keterangan
) {}
