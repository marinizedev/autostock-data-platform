package br.com.marinize.gestaoestoqueveiculos.controller;

import br.com.marinize.gestaoestoqueveiculos.dto.VeiculoVitrineResponse;
import br.com.marinize.gestaoestoqueveiculos.entity.StatusVeiculo;
import br.com.marinize.gestaoestoqueveiculos.service.VeiculoService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/vitrine")
public class VitrineController {

    private final VeiculoService veiculoService;

    public VitrineController(VeiculoService veiculoService) {
        this.veiculoService = veiculoService;
    }

    @GetMapping("/veiculos")
    public List<VeiculoVitrineResponse> listarVeiculosDisponiveis() {
        return veiculoService.listar(null, null, null, null, null, null, StatusVeiculo.DISPONIVEL)
                .stream()
                .map(VeiculoVitrineResponse::de)
                .toList();
    }
}
