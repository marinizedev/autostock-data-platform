package br.com.marinize.gestaoestoqueveiculos.service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import br.com.marinize.gestaoestoqueveiculos.entity.PerfilAcesso;
import br.com.marinize.gestaoestoqueveiculos.entity.Usuario;
import br.com.marinize.gestaoestoqueveiculos.repository.UsuarioRepository;

@Component
public class UsuarioBootstrapService implements ApplicationRunner {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final List<ContaInicial> contas;

    public UsuarioBootstrapService(
            UsuarioRepository usuarios,
            PasswordEncoder passwordEncoder,
            @Value("${app.security.admin.username}") String adminUsername,
            @Value("${app.security.admin.password}") String adminPassword,
            @Value("${app.security.vendedor.username}") String vendedorUsername,
            @Value("${app.security.vendedor.password}") String vendedorPassword,
            @Value("${app.security.analista.username}") String analistaUsername,
            @Value("${app.security.analista.password}") String analistaPassword) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        validarConfiguracao(adminUsername, adminPassword, vendedorUsername, vendedorPassword,
                analistaUsername, analistaPassword);
        this.contas = List.of(
                new ContaInicial(adminUsername.trim(), adminPassword, Set.of(PerfilAcesso.ADMIN)),
                new ContaInicial(vendedorUsername.trim(), vendedorPassword, Set.of(PerfilAcesso.VENDEDOR)),
                new ContaInicial(analistaUsername.trim(), analistaPassword, Set.of(PerfilAcesso.ANALISTA)));
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Set<String> nomesConfigurados = contas.stream()
                .map(ContaInicial::username)
                .collect(java.util.stream.Collectors.toSet());

        usuarios.findAll().stream()
                .filter(Usuario::isGerenciadoPorConfiguracao)
                .filter(usuario -> !nomesConfigurados.contains(usuario.getUsername()))
                .forEach(Usuario::desativar);

        for (ContaInicial conta : contas) {
            var existente = usuarios.findByUsername(conta.username());
            if (existente.isPresent()) {
                Usuario usuario = existente.get();
                boolean senhaMudou = !passwordEncoder.matches(conta.password(), usuario.getPassword());
                if (senhaMudou || !usuario.getPerfis().equals(conta.perfis()) || !usuario.isEnabled()) {
                    usuario.atualizarCredenciais(passwordEncoder.encode(conta.password()), conta.perfis());
                }
                usuarios.save(usuario);
            } else {
                usuarios.save(new Usuario(conta.username(), passwordEncoder.encode(conta.password()), conta.perfis()));
            }
        }
    }

    private void validarConfiguracao(String adminUsername, String adminPassword,
                                     String vendedorUsername, String vendedorPassword,
                                     String analistaUsername, String analistaPassword) {
        var nomes = List.of(adminUsername.trim(), vendedorUsername.trim(), analistaUsername.trim());
        if (nomes.stream().anyMatch(String::isBlank)) {
            throw new IllegalStateException("Configure nomes de usuário não vazios para os três perfis no arquivo .env.");
        }
        Set<String> nomesNormalizados = nomes.stream()
                .map(nome -> nome.toLowerCase(Locale.ROOT))
                .collect(java.util.stream.Collectors.toSet());
        if (nomesNormalizados.size() != nomes.size()) {
            throw new IllegalStateException("Os nomes de usuário de admin, vendedor e analista devem ser diferentes.");
        }
        var senhas = List.of(adminPassword, vendedorPassword, analistaPassword);
        if (senhas.stream().anyMatch(senha -> senha.isBlank()
                || senha.startsWith("TROQUE_ISTO")
                || senha.length() < 14
                || senha.getBytes(StandardCharsets.UTF_8).length > 72)) {
            throw new IllegalStateException("As senhas dos três perfis devem ter de 14 a 72 bytes UTF-8.");
        }
        if (nomes.stream().anyMatch(nome -> nome.length() > 80)) {
            throw new IllegalStateException("Os nomes de usuário podem ter no máximo 80 caracteres.");
        }
    }

    private record ContaInicial(String username, String password, Set<PerfilAcesso> perfis) { }
}
