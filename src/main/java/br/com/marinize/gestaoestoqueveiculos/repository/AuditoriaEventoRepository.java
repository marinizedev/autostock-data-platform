package br.com.marinize.gestaoestoqueveiculos.repository;

import br.com.marinize.gestaoestoqueveiculos.entity.AuditoriaEvento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditoriaEventoRepository extends JpaRepository<AuditoriaEvento, Long> {

    @Query("""
            select evento
            from AuditoriaEvento evento
            where (:entidade is null or evento.entidade = :entidade)
              and (:acao is null or evento.acao = :acao)
              and (:ator is null or lower(evento.ator) like lower(concat('%', :ator, '%')))
              and (:desdeEpoch is null or evento.ocorridoEmEpochMs >= :desdeEpoch)
              and (:ateEpochExclusivo is null or evento.ocorridoEmEpochMs < :ateEpochExclusivo)
            """)
    Page<AuditoriaEvento> pesquisar(
            @Param("entidade") String entidade,
            @Param("acao") String acao,
            @Param("ator") String ator,
            @Param("desdeEpoch") Long desdeEpoch,
            @Param("ateEpochExclusivo") Long ateEpochExclusivo,
            Pageable pageable
    );
}