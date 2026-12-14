package cc.kertaskerja.realisasi_individu_service.rekin.web;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

@Schema(name = "KeteranganRekinRequest", description = "Payload untuk memperbarui keterangan realisasi rekin individu")
public record KeteranganRekinRequest(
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

        @NotNull(message = "Kode PK rekin tidak boleh kosong")
        @NotEmpty(message = "Kode PK rekin tidak boleh kosong")
        String kodePkRekin,

        @NotNull(message = "Kode indikator PK rekin tidak boleh kosong")
        @NotEmpty(message = "Kode indikator PK rekin tidak boleh kosong")
        String kodeIndikatorPKrekin,

        @NotNull(message = "Kode target PK rekin tidak boleh kosong")
        @NotEmpty(message = "Kode target PK rekin tidak boleh kosong")
        String kodeTargetPKrekin,

        @Schema(description = "Keterangan realisasi rekin individu", example = "Realisasi telah diverifikasi")
        String keterangan
) {}
