package br.com.marinize.gestaoestoqueveiculos.service;

import br.com.marinize.gestaoestoqueveiculos.dto.UsuarioPerfisRequest;
import br.com.marinize.gestaoestoqueveiculos.dto.UsuarioSenhaRequest;
import br.com.marinize.gestaoestoqueveiculos.entity.PerfilAcesso;
import br.com.marinize.gestaoestoqueveiculos.entity.Usuario;
import br.com.marinize.gestaoestoqueveiculos.exception.RegraNegocioException;
import br.com.marinize.gestaoestoqueveiculos.repository.UsuarioRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuditoriaService auditoriaService;

    @InjectMocks
    private UsuarioService usuarioService;

    @AfterEach
    void limparSessao() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void deveBloquearAlteracaoDePerfisDeContaGerenciadaPorConfiguracao() {
        Usuario usuario = contaConfigurada("admin-config", Set.of(PerfilAcesso.ADMIN));
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));

        assertThatThrownBy(() -> usuarioService.alterarPerfis(
                1L,
                new UsuarioPerfisRequest(Set.of(PerfilAcesso.ADMIN, PerfilAcesso.VENDEDOR))))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("gerenciada pela configuração");

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void deveBloquearDesativacaoDeContaGerenciadaPorConfiguracao() {
        Usuario usuario = contaConfigurada("admin-config", Set.of(PerfilAcesso.ADMIN));
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));

        assertThatThrownBy(() -> usuarioService.alterarStatus(1L, false))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("gerenciada pela configuração");

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void deveBloquearRedefinicaoDeSenhaDeContaGerenciadaPorConfiguracao() {
        Usuario usuario = contaConfigurada("admin-config", Set.of(PerfilAcesso.ADMIN));
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));

        assertThatThrownBy(() -> usuarioService.redefinirSenha(
                1L,
                new UsuarioSenhaRequest("Senha-Nova-Segura-2026!")))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("gerenciada pela configuração");

        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void deveImpedirAdministradorDeDesativarPropriaConta() {
        Usuario usuario = contaDaAplicacao("admin-app", Set.of(PerfilAcesso.ADMIN));
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        autenticarComo("admin-app");

        assertThatThrownBy(() -> usuarioService.alterarStatus(1L, false))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("própria conta");

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void deveImpedirAdministradorDeRemoverProprioPerfilAdmin() {
        Usuario usuario = contaDaAplicacao("admin-app", Set.of(PerfilAcesso.ADMIN));
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        autenticarComo("admin-app");

        assertThatThrownBy(() -> usuarioService.alterarPerfis(
                1L,
                new UsuarioPerfisRequest(Set.of(PerfilAcesso.VENDEDOR))))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("próprio perfil ADMIN");

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void deveImpedirDesativacaoDoUltimoAdministradorAtivo() {
        Usuario usuario = contaDaAplicacao("outro-admin", Set.of(PerfilAcesso.ADMIN));
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.countAtivosComPerfil(PerfilAcesso.ADMIN)).thenReturn(1L);
        autenticarComo("admin-app");

        assertThatThrownBy(() -> usuarioService.alterarStatus(1L, false))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("último administrador ativo");

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void deveImpedirRemocaoDoPerfilAdminDoUltimoAdministradorAtivo() {
        Usuario usuario = contaDaAplicacao("outro-admin", Set.of(PerfilAcesso.ADMIN));
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.countAtivosComPerfil(PerfilAcesso.ADMIN)).thenReturn(1L);
        autenticarComo("admin-app");

        assertThatThrownBy(() -> usuarioService.alterarPerfis(
                1L,
                new UsuarioPerfisRequest(Set.of(PerfilAcesso.VENDEDOR))))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("último administrador ativo");

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void devePermitirDesativarEReativarUsuarioCriadoPelaAplicacao() {
        Usuario usuario = contaDaAplicacao("vendedor-teste", Set.of(PerfilAcesso.VENDEDOR));
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocacao -> invocacao.getArgument(0));
        autenticarComo("admin-app");

        UsuarioResponseAssertions.assertEnabled(
                usuarioService.alterarStatus(1L, false),
                false
        );
        UsuarioResponseAssertions.assertEnabled(
                usuarioService.alterarStatus(1L, true),
                true
        );

        verify(usuarioRepository, org.mockito.Mockito.times(2)).save(usuario);
    }

    @Test
    void devePermitirRedefinirSenhaDeUsuarioCriadoPelaAplicacao() {
        Usuario usuario = contaDaAplicacao("vendedor-teste", Set.of(PerfilAcesso.VENDEDOR));
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(passwordEncoder.encode("Senha-Nova-Segura-2026!"))
                .thenReturn("HASH_NOVO_NAO_DEVE_IR_PARA_AUDITORIA");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocacao -> invocacao.getArgument(0));
        autenticarComo("admin-app");

        usuarioService.redefinirSenha(
                1L,
                new UsuarioSenhaRequest("Senha-Nova-Segura-2026!"));

        verify(passwordEncoder).encode("Senha-Nova-Segura-2026!");
        verify(usuarioRepository).save(usuario);
        verify(auditoriaService).registrar(
                org.mockito.ArgumentMatchers.eq("USUARIO"),
                any(),
                org.mockito.ArgumentMatchers.eq("SENHA_REDEFINIDA"),
                any(),
                any());
    }

    @Test
    void auditoriaDeSenhaNaoDeveConterSenhaNemHash() {
        Usuario usuario = contaDaAplicacao("vendedor-teste", Set.of(PerfilAcesso.VENDEDOR));
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(passwordEncoder.encode("Senha-Nova-Segura-2026!"))
                .thenReturn("$2a$10$hash-ficticio-nao-deve-ser-auditado");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocacao -> invocacao.getArgument(0));
        autenticarComo("admin-app");

        usuarioService.redefinirSenha(
                1L,
                new UsuarioSenhaRequest("Senha-Nova-Segura-2026!"));

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(auditoriaService).registrar(
                org.mockito.ArgumentMatchers.eq("USUARIO"),
                any(),
                org.mockito.ArgumentMatchers.eq("SENHA_REDEFINIDA"),
                captor.capture(),
                captor.capture());

        String dadosAuditados = captor.getAllValues().toString();
        assertThat(dadosAuditados).doesNotContain("Senha-Nova-Segura-2026!");
        assertThat(dadosAuditados).doesNotContain("$2a$");
        assertThat(dadosAuditados).doesNotContain("passwordHash");
    }

    private Usuario contaConfigurada(String username, Set<PerfilAcesso> perfis) {
        return new Usuario(username, "HASH_CONFIGURADO", perfis);
    }

    private Usuario contaDaAplicacao(String username, Set<PerfilAcesso> perfis) {
        return new Usuario(username, "HASH_APLICACAO", perfis, false);
    }

    private void autenticarComo(String username) {
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken(username, null, "ROLE_ADMIN")
        );
    }

    /**
     * Mantém a asserção de status isolada do restante do teste.
     */
    private static final class UsuarioResponseAssertions {
        private static void assertEnabled(
                br.com.marinize.gestaoestoqueveiculos.dto.UsuarioResponse response,
                boolean esperado) {
            assertThat(response.enabled()).isEqualTo(esperado);
        }
    }
}