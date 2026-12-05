package br.com.marinize.gestaoestoqueveiculos.dto;

import jakarta.validation.constraints.NotBlank;

public record UsuarioSenhaRequest(
        @NotBlank(message = "A nova senha é obrigatória.")
        String novaSenha
) { }
