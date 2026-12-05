package br.com.marinize.gestaoestoqueveiculos.security;

import br.com.marinize.gestaoestoqueveiculos.controller.MarcaController;
import br.com.marinize.gestaoestoqueveiculos.dto.MarcaRequest;
import br.com.marinize.gestaoestoqueveiculos.dto.MarcaResponse;
import br.com.marinize.gestaoestoqueveiculos.entity.PerfilAcesso;
import br.com.marinize.gestaoestoqueveiculos.entity.Usuario;
import br.com.marinize.gestaoestoqueveiculos.repository.UsuarioRepository;
import br.com.marinize.gestaoestoqueveiculos.service.MarcaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = MarcaController.class)
@Import({SecurityConfig.class, AdminUserConfig.class})
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MarcaService marcaService;

    @MockitoBean
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void consultaCompletaDeMarcasExigeLogin() throws Exception {
        mockMvc.perform(get("/api/marcas"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveNegarCadastroSemLoginMesmoComTokenCsrf() throws Exception {
        mockMvc.perform(post("/api/marcas")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"nome":"Toyota"}
                            """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveNegarCadastroParaPerfilSemPermissaoAdmin() throws Exception {
        mockMvc.perform(post("/api/marcas")
                        .with(user("vendedor1").roles("VENDEDOR"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"nome":"Toyota"}
                            """))
                .andExpect(status().isForbidden());
    }

    @Test
    void deveNegarAlteracaoSemTokenCsrfMesmoComAdministrador() throws Exception {
        mockMvc.perform(post("/api/marcas")
                        .with(user("test-admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"nome":"Toyota"}
                            """))
                .andExpect(status().isForbidden());
    }

    @Test
    void administradorPodeCadastrarComTokenCsrfValido() throws Exception {
        when(marcaService.criar(any(MarcaRequest.class)))
                .thenReturn(new MarcaResponse(2L, "Honda"));

        mockMvc.perform(post("/api/marcas")
                        .with(user("test-admin").roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"nome":"Honda"}
                            """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Honda"));
    }

    @Test
    void loginRealCriaSessaoComSucesso() throws Exception {
        when(usuarioRepository.findByUsername("test-admin"))
                .thenReturn(Optional.of(new Usuario(
                        "test-admin",
                        passwordEncoder.encode("Teste-Apenas-Teste-2026!"),
                        Set.of(PerfilAcesso.ADMIN))));

        MvcResult resultadoLogin = mockMvc.perform(post("/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("username", "test-admin")
                        .param("password", "Teste-Apenas-Teste-2026!"))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        MockHttpSession sessao =
                (MockHttpSession) resultadoLogin.getRequest().getSession(false);

        assertThat(sessao).isNotNull();
    }
}
