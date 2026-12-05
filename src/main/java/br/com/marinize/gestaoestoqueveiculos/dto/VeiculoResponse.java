package br.com.marinize.gestaoestoqueveiculos.dto;

import br.com.marinize.gestaoestoqueveiculos.entity.StatusVeiculo;
import br.com.marinize.gestaoestoqueveiculos.entity.TipoVeiculo;
import java.math.BigDecimal;
import java.time.LocalDate;

public record VeiculoResponse(
        Long id,
        Long modeloId,
        String modelo,
        Long marcaId,
        String marca,
        TipoVeiculo tipo,
        Integer anoFabricacao,
        String cor,
        BigDecimal preco,
        Integer quilometragem,
        StatusVeiculo status,
        LocalDate dataEntradaEstoque,
        boolean entradaDataEstimada
) {
        public VeiculoResponse(
            Long id,
            Long modeloId,
            String modelo,
            Long marcaId,
            String marca,
            TipoVeiculo tipo,
            Integer anoFabricacao,
            String cor,
            BigDecimal preco,
            Integer quilometragem,
            StatusVeiculo status
    ) {
        this(
            id,
            modeloId,
            modelo,
            marcaId,
            marca,
            tipo,
            anoFabricacao,
            cor,
            preco,
            quilometragem,
            status,
            null,
            true
        );
    }
 }
 