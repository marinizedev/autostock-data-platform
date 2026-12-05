package br.com.marinize.gestaoestoqueveiculos.dto;

import br.com.marinize.gestaoestoqueveiculos.entity.StatusVeiculo;

import java.time.Instant;

public record MovimentacaoEstoqueResponse(
        Long id,
        Long veiculoId,
        StatusVeiculo statusAnterior,
        StatusVeiculo statusNovo,
        String motivo,
        String ator,
        Instant ocorridoEm
) { }
