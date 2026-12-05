package br.com.marinize.gestaoestoqueveiculos.controller;

import br.com.marinize.gestaoestoqueveiculos.dto.AuditoriaResponse;
import br.com.marinize.gestaoestoqueveiculos.repository.UsuarioRepository;
import br.com.marinize.gestaoestoqueveiculos.service.AuditoriaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AuditoriaController.class)
@Import({
        br.com.marinize.gestaoestoqueveiculos.security.SecurityConfig.class,
        br.com.marinize.gestaoestoqueveiculos.security.AdminUserConfig.class
})
class AuditoriaControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuditoriaService auditoriaService;

    @MockitoBean
    private UsuarioRepository usuarioRepository;

    @Test
    void administradorPodeListarAuditoriaSemFiltros() throws Exception {
        when(auditoriaService.listar(
                isNull(),
                isNull(),
                isNull(),
                isNull(),
                isNull(),
                any()))
                .thenReturn(paginaComUmEvento());

        mockMvc.perform(get("/api/auditoria")
                        .with(user("admin-teste").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].entidade").value("USUARIO"))
                .andExpect(jsonPath("$.content[0].acao").value("CRIADO"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void administradorPodeFiltrarPorEntidadeAcaoEAtor() throws Exception {
        when(auditoriaService.listar(
                any(),
                any(),
                any(),
                any(),
                any(),
                any()))
                .thenReturn(paginaComUmEvento());

        mockMvc.perform(get("/api/auditoria")
                        .param("entidade", "usuario")
                        .param("acao", "perfis_alterados")
                        .param("ator", "admin")
                        .with(user("admin-teste").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void administradorPodeFiltrarPorPeriodo() throws Exception {
        when(auditoriaService.listar(
                any(),
                any(),
                any(),
                any(),
                any(),
                any()))
                .thenReturn(paginaComUmEvento());

        mockMvc.perform(get("/api/auditoria")
                        .param("desde", "2026-11-01")
                        .param("ate", "2026-11-30")
                        .with(user("admin-teste").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].ator").value("admin-teste"));
    }

    @Test
    void administradorPodeControlarPaginaETamanho() throws Exception {
        when(auditoriaService.listar(
                any(),
                any(),
                any(),
                any(),
                any(),
                any()))
                .thenReturn(paginaComUmEvento());

        mockMvc.perform(get("/api/auditoria")
                        .param("pagina", "2")
                        .param("tamanho", "20")
                        .with(user("admin-teste").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.number").value(0));
    }

    @Test
    void paginaNegativaDeveRetornar400() throws Exception {
        mockMvc.perform(get("/api/auditoria")
                        .param("pagina", "-1")
                        .with(user("admin-teste").roles("ADMIN")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void tamanhoMaiorQueCemDeveRetornar400() throws Exception {
        mockMvc.perform(get("/api/auditoria")
                        .param("tamanho", "101")
                        .with(user("admin-teste").roles("ADMIN")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void dataInicialPosteriorADataFinalDeveRetornar400() throws Exception {
        mockMvc.perform(get("/api/auditoria")
                        .param("desde", "2026-12-01")
                        .param("ate", "2026-11-01")
                        .with(user("admin-teste").roles("ADMIN")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void visitanteNaoPodeConsultarAuditoria() throws Exception {
        mockMvc.perform(get("/api/auditoria"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void vendedorNaoPodeConsultarAuditoria() throws Exception {
        mockMvc.perform(get("/api/auditoria")
                        .with(user("vendedor-teste").roles("VENDEDOR")))
                .andExpect(status().isForbidden());
    }

    @Test
    void analistaNaoPodeConsultarAuditoria() throws Exception {
        mockMvc.perform(get("/api/auditoria")
                        .with(user("analista-teste").roles("ANALISTA")))
                .andExpect(status().isForbidden());
    }

    @Test
    void respostaDeAuditoriaNaoDeveExporCamposDeSenha() throws Exception {
        when(auditoriaService.listar(
                any(),
                any(),
                any(),
                any(),
                any(),
                any()))
                .thenReturn(paginaComUmEvento());

        mockMvc.perform(get("/api/auditoria")
                        .with(user("admin-teste").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].password").doesNotExist())
                .andExpect(jsonPath("$.content[0].passwordHash").doesNotExist());
    }

    private PageImpl<AuditoriaResponse> paginaComUmEvento() {
        AuditoriaResponse evento = new AuditoriaResponse(
                1L,
                "USUARIO",
                10L,
                "CRIADO",
                "admin-teste",
                null,
                "{\"username\":\"vendedor-teste\"}",
                Instant.parse("2026-11-27T16:00:00Z")
        );

        return new PageImpl<>(
                List.of(evento),
                PageRequest.of(
                        0,
                        50,
                        Sort.by(Sort.Direction.DESC, "ocorridoEmEpochMs")),
                1
        );
    }
}