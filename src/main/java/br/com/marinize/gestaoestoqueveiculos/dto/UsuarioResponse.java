package br.com.marinize.gestaoestoqueveiculos.dto;

import br.com.marinize.gestaoestoqueveiculos.entity.PerfilAcesso;

import java.util.Set;

public record UsuarioResponse(
        Long id,
        String username,
        boolean enabled,
        Set<PerfilAcesso> perfis,
        boolean gerenciadoPorConfiguracao
) { }