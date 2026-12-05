package br.com.marinize.gestaoestoqueveiculos.repository;

import br.com.marinize.gestaoestoqueveiculos.entity.PerfilAcesso;
import br.com.marinize.gestaoestoqueveiculos.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByUsername(String username);

    List<Usuario> findAllByOrderByUsernameAsc();

    @Query("""
            select count(u)
            from Usuario u
            join u.perfis perfil
            where u.enabled = true
              and perfil = :perfil
            """)
    long countAtivosComPerfil(@Param("perfil") PerfilAcesso perfil);
}