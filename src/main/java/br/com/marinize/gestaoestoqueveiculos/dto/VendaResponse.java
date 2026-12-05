package br.com.marinize.gestaoestoqueveiculos.dto;

import br.com.marinize.gestaoestoqueveiculos.entity.FormaPagamento;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record VendaResponse(
        Long id,
        Long veiculoId,
        String clienteNome,
        BigDecimal valorFinal,
        LocalDate dataVenda,
        FormaPagamento formaPagamento,
        String vendedor,
        String observacao,
        Instant registradoEm
) { }
