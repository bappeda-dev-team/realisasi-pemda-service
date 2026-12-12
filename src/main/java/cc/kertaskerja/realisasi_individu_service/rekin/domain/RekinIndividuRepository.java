package cc.kertaskerja.realisasi_individu_service.rekin.domain;

import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface RekinIndividuRepository extends ReactiveCrudRepository<RekinIndividu, Long> {
    Flux<RekinIndividu> findAllByNipAndTahun(String nip, String tahun);

    Flux<RekinIndividu> findAllByNipAndTahunAndBulan(String nip, String tahun, String bulan);

    Flux<RekinIndividu> findAllByKodeOpdAndTahunAndBulanAndLevelPegawai(String kodeOpd, String tahun, String bulan, String levelPegawai);

    Flux<RekinIndividu> findAllByKodeOpdAndNipAndTahunAndBulanAndLevelPegawai(String kodeOpd, String nip, String tahun, String bulan, String levelPegawai);

    Flux<RekinIndividu> findAllByKodeOpdAndNipAndTahun(String kodeOpd, String nip, String tahun);

    Flux<RekinIndividu> findAllByKodeOpdAndTahun(String kodeOpd, String tahun);

    Mono<RekinIndividu> findFirstByKodeOpdAndNipAndTahunAndBulanAndLevelPegawaiAndKodePkRekinAndKodeIndikatorPkRekinAndKodeTargetPkRekin(
            String kodeOpd, String nip, String tahun, String bulan, String levelPegawai,
            String kodePkRekin, String kodeIndikatorPkRekin, String kodeTargetPkRekin);
}
