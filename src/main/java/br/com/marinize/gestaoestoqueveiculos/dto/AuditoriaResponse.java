package br.com.marinize.gestaoestoqueveiculos.dto;

import java.time.Instant;

public record AuditoriaResponse(
        Long id,
        String entidade,
        Long registroId,
        String acao,
        String ator,
        String antesJson,
        String depoisJson,
        Instant ocorridoEm
) { }
