package br.com.marinize.gestaoestoqueveiculos.repository;

import br.com.marinize.gestaoestoqueveiculos.entity.AuditoriaEvento;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(showSql = false)
class AuditoriaEventoRepositoryFilterTest {

    @Autowired
    private AuditoriaEventoRepository repository;

    private long inicioDia;
    private long meioDia;
    private long fimDia;
    private long diaSeguinte;

    @BeforeEach
    void prepararDados() {
        repository.deleteAll();

        inicioDia = Instant.parse("2026-11-27T00:00:00Z").toEpochMilli();
        meioDia = Instant.parse("2026-11-27T12:00:00Z").toEpochMilli();
        fimDia = Instant.parse("2026-11-27T23:59:59Z").toEpochMilli();
        diaSeguinte = Instant.parse("2026-11-28T00:00:00Z").toEpochMilli();

        repository.saveAll(List.of(
                new AuditoriaEvento(
                        "USUARIO",
                        10L,
                        "CRIADO",
                        "admin-teste",
                        null,
                        "{\"username\":\"vendedor-teste\"}",
                        inicioDia),
                new AuditoriaEvento(
                        "USUARIO",
                        10L,
                        "PERFIS_ALTERADOS",
                        "Admin-Teste",
                        "{\"perfis\":[\"VENDEDOR\"]}",
                        "{\"perfis\":[\"ANALISTA\"]}",
                        meioDia),
                new AuditoriaEvento(
                        "VEICULO",
                        28L,
                        "VENDA_REGISTRADA",
                        "vendedor-teste",
                        null,
                        "{\"status\":\"VENDIDO\"}",
                        fimDia),
                new AuditoriaEvento(
                        "USUARIO",
                        10L,
                        "SENHA_REDEFINIDA",
                        "admin-master",
                        "{\"username\":\"vendedor-teste\"}",
                        "{\"username\":\"vendedor-teste\"}",
                        diaSeguinte)
        ));

        repository.flush();
    }

    @Test
    void devePesquisarSemFiltrosOrdenandoDoMaisNovoParaOMaisAntigo() {
        Page<AuditoriaEvento> pagina = repository.pesquisar(
                null,
                null,
                null,
                null,
                null,
                PageRequest.of(0, 50, ordenacaoDescendente())
        );

        assertThat(pagina.getTotalElements()).isEqualTo(4);
        assertThat(pagina.getContent())
                .extracting(AuditoriaEvento::getAcao)
                .containsExactly(
                        "SENHA_REDEFINIDA",
                        "VENDA_REGISTRADA",
                        "PERFIS_ALTERADOS",
                        "CRIADO"
                );
    }

    @Test
    void deveFiltrarPorEntidadeExata() {
        Page<AuditoriaEvento> pagina = repository.pesquisar(
                "USUARIO",
                null,
                null,
                null,
                null,
                PageRequest.of(0, 50, ordenacaoDescendente())
        );

        assertThat(pagina.getTotalElements()).isEqualTo(3);
        assertThat(pagina.getContent())
                .extracting(AuditoriaEvento::getEntidade)
                .containsOnly("USUARIO");
    }

    @Test
    void deveFiltrarPorAcaoExata() {
        Page<AuditoriaEvento> pagina = repository.pesquisar(
                "USUARIO",
                "PERFIS_ALTERADOS",
                null,
                null,
                null,
                PageRequest.of(0, 50, ordenacaoDescendente())
        );

        assertThat(pagina.getTotalElements()).isEqualTo(1);
        assertThat(pagina.getContent().get(0).getAtor()).isEqualTo("Admin-Teste");
    }

    @Test
    void deveFiltrarAtorParcialSemDiferenciarMaiusculas() {
        Page<AuditoriaEvento> pagina = repository.pesquisar(
                null,
                null,
                "ADMIN-TESTE",
                null,
                null,
                PageRequest.of(0, 50, ordenacaoDescendente())
        );

        assertThat(pagina.getTotalElements()).isEqualTo(2);
        assertThat(pagina.getContent())
                .extracting(AuditoriaEvento::getAtor)
                .containsExactly("Admin-Teste", "admin-teste");
    }

    @Test
    void deveIncluirAsDuasExtremidadesDoPeriodoUsandoLimiteFinalExclusivo() {
        Page<AuditoriaEvento> pagina = repository.pesquisar(
                null,
                null,
                null,
                inicioDia,
                diaSeguinte,
                PageRequest.of(0, 50, ordenacaoDescendente())
        );

        assertThat(pagina.getTotalElements()).isEqualTo(3);
        assertThat(pagina.getContent())
                .extracting(AuditoriaEvento::getOcorridoEmEpochMs)
                .containsExactly(fimDia, meioDia, inicioDia);
    }

    @Test
    void deveCombinarEntidadeAcaoEAtor() {
        Page<AuditoriaEvento> pagina = repository.pesquisar(
                "USUARIO",
                "PERFIS_ALTERADOS",
                "admin",
                null,
                null,
                PageRequest.of(0, 50, ordenacaoDescendente())
        );

        assertThat(pagina.getTotalElements()).isEqualTo(1);
        assertThat(pagina.getContent().get(0).getRegistroId()).isEqualTo(10L);
    }

    @Test
    void deveRespeitarPaginacao() {
        Page<AuditoriaEvento> pagina = repository.pesquisar(
                null,
                null,
                null,
                null,
                null,
                PageRequest.of(1, 2, ordenacaoDescendente())
        );

        assertThat(pagina.getTotalElements()).isEqualTo(4);
        assertThat(pagina.getContent()).hasSize(2);
        assertThat(pagina.getNumber()).isEqualTo(1);
        assertThat(pagina.getSize()).isEqualTo(2);
    }

    private Sort ordenacaoDescendente() {
        return Sort.by(Sort.Direction.DESC, "ocorridoEmEpochMs");
    }
}