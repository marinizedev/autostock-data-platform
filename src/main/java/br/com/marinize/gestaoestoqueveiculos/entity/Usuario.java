package br.com.marinize.gestaoestoqueveiculos.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Entity
@Table(name = "usuario", uniqueConstraints =
        @UniqueConstraint(name = "uq_usuario_username", columnNames = "username"))
public class Usuario extends EntidadeBase implements UserDetails {

    @Column(nullable = false, length = 80)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "gerenciado_por_config", nullable = false)
    private boolean gerenciadoPorConfiguracao;

    @ElementCollection(fetch = FetchType.EAGER)
    @Enumerated(EnumType.STRING)
    @CollectionTable(name = "usuario_roles", joinColumns = @JoinColumn(name = "usuario_id"))
    @Column(name = "perfil", nullable = false, length = 20)
    private Set<PerfilAcesso> perfis = new LinkedHashSet<>();

    protected Usuario() { }

    public Usuario(String username, String passwordHash, Set<PerfilAcesso> perfis) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.perfis = new LinkedHashSet<>(perfis);
        this.enabled = true;
        this.gerenciadoPorConfiguracao = true;
    }

    public Usuario(String username, String passwordHash, Set<PerfilAcesso> perfis,
                   boolean gerenciadoPorConfiguracao) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.perfis = new LinkedHashSet<>(perfis);
        this.enabled = true;
        this.gerenciadoPorConfiguracao = gerenciadoPorConfiguracao;
    }

    public void atualizarCredenciais(String passwordHash, Set<PerfilAcesso> perfis) {
        this.passwordHash = passwordHash;
        this.perfis = new LinkedHashSet<>(perfis);
        this.enabled = true;
        this.gerenciadoPorConfiguracao = true;
    }

    public void desativar() { this.enabled = false; }
    public boolean isGerenciadoPorConfiguracao() { return gerenciadoPorConfiguracao; }

    public void alterarPerfis(Set<PerfilAcesso> novosPerfis) {
        this.perfis = new LinkedHashSet<>(novosPerfis);
    }

    public void redefinirSenha(String novoPasswordHash) {
        this.passwordHash = novoPasswordHash;
    }

    public void ativar() {
        this.enabled = true;
    }

    public boolean possuiPerfil(PerfilAcesso perfil) {
        return this.perfis.contains(perfil);
    }

    public Set<PerfilAcesso> getPerfis() {
        return Set.copyOf(perfis);
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return perfis.stream()
                .map(perfil -> new SimpleGrantedAuthority("ROLE_" + perfil.name()))
                .collect(Collectors.toUnmodifiableSet());
    }

    @Override public String getPassword() { return passwordHash; }
    @Override public String getUsername() { return username; }
    @Override public boolean isEnabled() { return enabled; }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
}
