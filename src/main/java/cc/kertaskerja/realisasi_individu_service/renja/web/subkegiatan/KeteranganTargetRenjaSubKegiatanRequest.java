package cc.kertaskerja.realisasi_individu_service.renja.web.subkegiatan;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Payload untuk memperbarui keterangan target renja individu tingkat SUBKEGIATAN")
public record KeteranganTargetRenjaSubKegiatanRequest(
        @NotNull @NotEmpty String kodeOpd,
        @NotNull @NotEmpty String nip,
        @NotNull @NotEmpty String levelPegawai,
        @NotNull @NotEmpty String kodeSubKegiatan,
        @NotNull @NotEmpty String kodeIndikator,
        @NotNull @NotEmpty String kodeTarget,
        @NotNull @NotEmpty String kodePagu,
        @NotNull @NotEmpty String tahun,
        @NotNull @NotEmpty String bulan,
        String keterangan
) {}
