package br.com.marinize.gestaoestoqueveiculos.dto;

import br.com.marinize.gestaoestoqueveiculos.entity.PerfilAcesso;
import jakarta.validation.constraints.NotEmpty;

import java.util.Set;

public record UsuarioPerfisRequest(
        @NotEmpty(message = "O usuário deve possuir pelo menos um perfil.")
        Set<PerfilAcesso> perfis
) { }