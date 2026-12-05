package br.com.marinize.gestaoestoqueveiculos.dto;

import br.com.marinize.gestaoestoqueveiculos.entity.PerfilAcesso;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record UsuarioCriacaoRequest(
        @NotBlank(message = "O nome de usuário é obrigatório.")
        @Size(max = 80, message = "O nome de usuário deve ter no máximo 80 caracteres.")
        String username,

        @NotBlank(message = "A senha é obrigatória.")
        String password,

        @NotEmpty(message = "Informe pelo menos um perfil de acesso.")
        Set<PerfilAcesso> perfis
) { }
