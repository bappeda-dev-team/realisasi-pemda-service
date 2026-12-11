package cc.kertaskerja.realisasi_individu_service.renaksi.domain;

import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface RenaksiIndividuRepository extends ReactiveCrudRepository<RenaksiIndividu, Long> {
    Flux<RenaksiIndividu> findAllByKodeOpdAndNipAndKodeRekin(String kodeOpd, String nip, String kodeRekin);

    Flux<RenaksiIndividu> findAllByKodeOpdAndNipAndTahunAndLevelPegawaiAndBulan(String kodeOpd, String nip, String tahun, String levelPegawai, String bulan);

    Flux<RenaksiIndividu> findAllByKodeOpdAndTahunAndBulan(String kodeOpd, String tahun, String bulan);

    Flux<RenaksiIndividu> findAllByKodeOpdAndNipAndTahun(String kodeOpd, String nip, String tahun);

    Flux<RenaksiIndividu> findAllByKodeOpdAndTahun(String kodeOpd, String tahun);

    Flux<RenaksiIndividu> findAllByKodeOpdAndNipAndKodeRekinAndTahunAndLevelPegawaiAndBulan(
            String kodeOpd, String nip, String kodeRekin, String tahun, String levelPegawai, String bulan
    );

    Mono<RenaksiIndividu> findFirstByKodeOpdAndNipAndKodeRekinAndKodeRenaksiAndKodePelaksanaanAndTahunAndLevelPegawaiAndBulan(
            String kodeOpd, String nip, String kodeRekin,
            String kodeRenaksi, String kodePelaksanaan,
            String tahun, String levelPegawai, String bulan
    );
}
