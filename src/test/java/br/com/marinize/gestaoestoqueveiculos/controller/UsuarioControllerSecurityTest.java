package br.com.marinize.gestaoestoqueveiculos.controller;

import br.com.marinize.gestaoestoqueveiculos.dto.UsuarioResponse;
import br.com.marinize.gestaoestoqueveiculos.entity.PerfilAcesso;
import br.com.marinize.gestaoestoqueveiculos.repository.UsuarioRepository;
import br.com.marinize.gestaoestoqueveiculos.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = UsuarioController.class)
@Import({
        br.com.marinize.gestaoestoqueveiculos.security.SecurityConfig.class,
        br.com.marinize.gestaoestoqueveiculos.security.AdminUserConfig.class
})
class UsuarioControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UsuarioService usuarioService;

    @MockitoBean
    private UsuarioRepository usuarioRepository;

    @Test
    void listagemSemLoginDeveRetornar401() throws Exception {
        mockMvc.perform(get("/api/usuarios"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void vendedorNaoPodeListarUsuarios() throws Exception {
        mockMvc.perform(get("/api/usuarios")
                        .with(user("vendedor-teste").roles("VENDEDOR")))
                .andExpect(status().isForbidden());
    }

    @Test
    void analistaNaoPodeListarUsuarios() throws Exception {
        mockMvc.perform(get("/api/usuarios")
                        .with(user("analista-teste").roles("ANALISTA")))
                .andExpect(status().isForbidden());
    }

    @Test
    void administradorPodeListarUsuarios() throws Exception {
        when(usuarioService.listar()).thenReturn(List.of(
                new UsuarioResponse(
                        1L,
                        "admin-teste",
                        true,
                        Set.of(PerfilAcesso.ADMIN),
                        true)
        ));

        mockMvc.perform(get("/api/usuarios")
                        .with(user("admin-teste").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("admin-teste"))
                .andExpect(jsonPath("$[0].enabled").value(true))
                .andExpect(jsonPath("$[0].password").doesNotExist())
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist());
    }

    @Test
    void vendedorNaoPodeAlterarPerfis() throws Exception {
        mockMvc.perform(put("/api/usuarios/10/perfis")
                        .with(user("vendedor-teste").roles("VENDEDOR"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"perfis":["ANALISTA"]}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void analistaNaoPodeAlterarPerfis() throws Exception {
        mockMvc.perform(put("/api/usuarios/10/perfis")
                        .with(user("analista-teste").roles("ANALISTA"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"perfis":["VENDEDOR"]}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void administradorPodeAlterarPerfisComCsrf() throws Exception {
        when(usuarioService.alterarPerfis(eq(10L), any()))
                .thenReturn(new UsuarioResponse(
                        10L,
                        "vendedor-teste",
                        true,
                        Set.of(PerfilAcesso.ANALISTA),
                        false));

        mockMvc.perform(put("/api/usuarios/10/perfis")
                        .with(user("admin-teste").roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"perfis":["ANALISTA"]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("vendedor-teste"))
                .andExpect(jsonPath("$.perfis[0]").value("ANALISTA"));
    }

    @Test
    void alteracaoDePerfisSemCsrfDeveRetornar403() throws Exception {
        mockMvc.perform(put("/api/usuarios/10/perfis")
                        .with(user("admin-teste").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"perfis":["ANALISTA"]}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void administradorPodeAlterarStatusComCsrf() throws Exception {
        when(usuarioService.alterarStatus(10L, false))
                .thenReturn(new UsuarioResponse(
                        10L,
                        "vendedor-teste",
                        false,
                        Set.of(PerfilAcesso.VENDEDOR),
                        false));

        mockMvc.perform(patch("/api/usuarios/10/status")
                        .param("ativo", "false")
                        .with(user("admin-teste").roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));
    }

    @Test
    void vendedorNaoPodeAlterarStatus() throws Exception {
        mockMvc.perform(patch("/api/usuarios/10/status")
                        .param("ativo", "false")
                        .with(user("vendedor-teste").roles("VENDEDOR"))
                        .with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void administradorPodeRedefinirSenhaComCsrf() throws Exception {
        mockMvc.perform(post("/api/usuarios/10/redefinir-senha")
                        .with(user("admin-teste").roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"novaSenha":"Senha-Nova-Segura-2026!"}
                                """))
                .andExpect(status().isNoContent());
    }

    @Test
    void analistaNaoPodeRedefinirSenha() throws Exception {
        mockMvc.perform(post("/api/usuarios/10/redefinir-senha")
                        .with(user("analista-teste").roles("ANALISTA"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"novaSenha":"Senha-Nova-Segura-2026!"}
                                """))
                .andExpect(status().isForbidden());
    }
}