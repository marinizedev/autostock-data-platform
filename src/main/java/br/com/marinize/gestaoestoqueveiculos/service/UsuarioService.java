package br.com.marinize.gestaoestoqueveiculos.service;

import br.com.marinize.gestaoestoqueveiculos.dto.UsuarioCriacaoRequest;
import br.com.marinize.gestaoestoqueveiculos.dto.UsuarioPerfisRequest;
import br.com.marinize.gestaoestoqueveiculos.dto.UsuarioResponse;
import br.com.marinize.gestaoestoqueveiculos.dto.UsuarioSenhaRequest;
import br.com.marinize.gestaoestoqueveiculos.entity.PerfilAcesso;
import br.com.marinize.gestaoestoqueveiculos.entity.Usuario;
import br.com.marinize.gestaoestoqueveiculos.exception.RecursoNaoEncontradoException;
import br.com.marinize.gestaoestoqueveiculos.exception.RegraNegocioException;
import br.com.marinize.gestaoestoqueveiculos.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class UsuarioService {

    private static final int SENHA_MIN_BYTES = 14;
    private static final int SENHA_MAX_BYTES = 72;

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditoriaService auditoriaService;

    public UsuarioService(UsuarioRepository usuarioRepository,
                          PasswordEncoder passwordEncoder,
                          AuditoriaService auditoriaService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditoriaService = auditoriaService;
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAllByOrderByUsernameAsc()
                .stream()
                .map(this::paraResponse)
                .toList();
    }

    public UsuarioResponse criar(UsuarioCriacaoRequest request) {
        String username = normalizarUsername(request.username());
        validarSenha(request.password());
        validarPerfis(request.perfis());

        if (usuarioRepository.findByUsername(username).isPresent()) {
            throw new RegraNegocioException("Já existe um usuário com esse nome.");
        }

        Usuario usuario = new Usuario(
                username,
                passwordEncoder.encode(request.password()),
                new LinkedHashSet<>(request.perfis()),
                false
        );

        UsuarioResponse criado = paraResponse(usuarioRepository.save(usuario));
        auditoriaService.registrar("USUARIO", criado.id(), "CRIADO", null, criado);
        return criado;
    }

    public UsuarioResponse alterarPerfis(Long id, UsuarioPerfisRequest request) {
        validarPerfis(request.perfis());

        Usuario usuario = obter(id);
        validarContaGerenciadaPorConfiguracao(usuario);
        impedirAlteracaoDoProprioAcesso(usuario, request.perfis());

        UsuarioResponse antes = paraResponse(usuario);

        boolean eraAdmin = usuario.possuiPerfil(PerfilAcesso.ADMIN);
        boolean continuaAdmin = request.perfis().contains(PerfilAcesso.ADMIN);

        if (usuario.isEnabled()
                && eraAdmin
                && !continuaAdmin
                && usuarioRepository.countAtivosComPerfil(PerfilAcesso.ADMIN) <= 1) {
            throw new RegraNegocioException(
                    "Não é possível remover o perfil ADMIN do último administrador ativo."
            );
        }

        usuario.alterarPerfis(new LinkedHashSet<>(request.perfis()));
        UsuarioResponse atualizado = paraResponse(usuarioRepository.save(usuario));
        auditoriaService.registrar("USUARIO", atualizado.id(), "PERFIS_ALTERADOS", antes, atualizado);
        return atualizado;
    }

    public UsuarioResponse alterarStatus(Long id, boolean ativo) {
        Usuario usuario = obter(id);
        validarContaGerenciadaPorConfiguracao(usuario);
        impedirDesativacaoDaPropriaConta(usuario, ativo);

        UsuarioResponse antes = paraResponse(usuario);

        if (!ativo
                && usuario.isEnabled()
                && usuario.possuiPerfil(PerfilAcesso.ADMIN)
                && usuarioRepository.countAtivosComPerfil(PerfilAcesso.ADMIN) <= 1) {
            throw new RegraNegocioException(
                    "Não é possível desativar o último administrador ativo."
            );
        }

        if (ativo) {
            usuario.ativar();
        } else {
            usuario.desativar();
        }

        UsuarioResponse atualizado = paraResponse(usuarioRepository.save(usuario));
        auditoriaService.registrar(
                "USUARIO",
                atualizado.id(),
                ativo ? "ATIVADO" : "DESATIVADO",
                antes,
                atualizado
        );
        return atualizado;
    }

    public void redefinirSenha(Long id, UsuarioSenhaRequest request) {
        validarSenha(request.novaSenha());

        Usuario usuario = obter(id);
        validarContaGerenciadaPorConfiguracao(usuario);

        usuario.redefinirSenha(passwordEncoder.encode(request.novaSenha()));
        usuarioRepository.save(usuario);

        MapAuditoria senhaAlterada = new MapAuditoria(usuario.getUsername());
        auditoriaService.registrar(
                "USUARIO",
                usuario.getId(),
                "SENHA_REDEFINIDA",
                senhaAlterada,
                senhaAlterada
        );
    }

    private void validarContaGerenciadaPorConfiguracao(Usuario usuario) {
        if (usuario.isGerenciadoPorConfiguracao()) {
            throw new RegraNegocioException(
                    "Esta conta é gerenciada pela configuração do ambiente e deve ser alterada no arquivo .env."
            );
        }
    }

    private void impedirAlteracaoDoProprioAcesso(
            Usuario usuario,
            Set<PerfilAcesso> novosPerfis) {
        if (!usuarioAtual().equalsIgnoreCase(usuario.getUsername())) {
            return;
        }

        if (!novosPerfis.contains(PerfilAcesso.ADMIN)) {
            throw new RegraNegocioException(
                    "Você não pode remover o próprio perfil ADMIN durante a sessão atual."
            );
        }
    }

    private void impedirDesativacaoDaPropriaConta(Usuario usuario, boolean ativo) {
        if (!ativo && usuarioAtual().equalsIgnoreCase(usuario.getUsername())) {
            throw new RegraNegocioException(
                    "Você não pode desativar a própria conta durante a sessão atual."
            );
        }
    }

    private String usuarioAtual() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return "";
        }

        return authentication.getName();
    }

    private Usuario obter(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado: " + id));
    }

    private String normalizarUsername(String username) {
        String valor = username == null ? "" : username.trim();
        if (valor.isBlank()) {
            throw new IllegalArgumentException("O nome de usuário é obrigatório.");
        }
        return valor;
    }

    private void validarPerfis(Set<PerfilAcesso> perfis) {
        if (perfis == null || perfis.isEmpty()) {
            throw new IllegalArgumentException("O usuário deve possuir pelo menos um perfil.");
        }
    }

    private void validarSenha(String senha) {
        if (senha == null || senha.isBlank()) {
            throw new IllegalArgumentException("A senha é obrigatória.");
        }

        int bytes = senha.getBytes(StandardCharsets.UTF_8).length;
        if (bytes < SENHA_MIN_BYTES || bytes > SENHA_MAX_BYTES) {
            throw new IllegalArgumentException(
                    "A senha deve possuir entre 14 e 72 bytes UTF-8."
            );
        }

        if (senha.startsWith("TROQUE_ISTO")) {
            throw new IllegalArgumentException("Não utilize a senha reservada de configuração.");
        }
    }

    private UsuarioResponse paraResponse(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getUsername(),
                usuario.isEnabled(),
                Set.copyOf(usuario.getPerfis()),
                usuario.isGerenciadoPorConfiguracao()
        );
    }

    private record MapAuditoria(String username) { }
}