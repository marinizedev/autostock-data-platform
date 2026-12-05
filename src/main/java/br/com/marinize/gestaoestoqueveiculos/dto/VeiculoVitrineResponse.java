package br.com.marinize.gestaoestoqueveiculos.dto;

import br.com.marinize.gestaoestoqueveiculos.entity.StatusVeiculo;
import br.com.marinize.gestaoestoqueveiculos.entity.TipoVeiculo;

import java.math.BigDecimal;

public record VeiculoVitrineResponse(
        Long id,
        String marca,
        String modelo,
        TipoVeiculo tipo,
        Integer anoFabricacao,
        String cor,
        BigDecimal preco,
        Integer quilometragem,
        StatusVeiculo status
) {
    public static VeiculoVitrineResponse de(VeiculoResponse veiculo) {
        return new VeiculoVitrineResponse(veiculo.id(), veiculo.marca(), veiculo.modelo(), veiculo.tipo(),
                veiculo.anoFabricacao(), veiculo.cor(), veiculo.preco(), veiculo.quilometragem(), veiculo.status());
    }
}
