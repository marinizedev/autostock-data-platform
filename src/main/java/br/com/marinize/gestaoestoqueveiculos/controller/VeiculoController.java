package br.com.marinize.gestaoestoqueveiculos.controller;

import br.com.marinize.gestaoestoqueveiculos.dto.VeiculoRequest;
import br.com.marinize.gestaoestoqueveiculos.dto.VeiculoResponse;
import br.com.marinize.gestaoestoqueveiculos.dto.MovimentacaoEstoqueResponse;
import br.com.marinize.gestaoestoqueveiculos.dto.VendaRequest;
import br.com.marinize.gestaoestoqueveiculos.dto.VendaResponse;
import br.com.marinize.gestaoestoqueveiculos.entity.StatusVeiculo;
import br.com.marinize.gestaoestoqueveiculos.entity.TipoVeiculo;
import br.com.marinize.gestaoestoqueveiculos.service.VeiculoService;
import br.com.marinize.gestaoestoqueveiculos.service.VendaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/veiculos")
public class VeiculoController {
    private final VeiculoService service;
    private final VendaService vendaService;
    public VeiculoController(VeiculoService service, VendaService vendaService) {
        this.service = service;
        this.vendaService = vendaService;
    }

    @GetMapping
    public List<VeiculoResponse> listar(
            @RequestParam(required = false) String marca,
            @RequestParam(required = false) String modelo,
            @RequestParam(required = false) TipoVeiculo tipo,
            @RequestParam(required = false) Integer ano,
            @RequestParam(required = false) BigDecimal precoMin,
            @RequestParam(required = false) BigDecimal precoMax,
            @RequestParam(required = false) StatusVeiculo status) {
        return service.listar(marca, modelo, tipo, ano, precoMin, precoMax, status);
    }
    @GetMapping("/{id}") public VeiculoResponse buscar(@PathVariable Long id) { return service.buscar(id); }
    @GetMapping("/{id}/movimentacoes")
    public List<MovimentacaoEstoqueResponse> historico(@PathVariable Long id) { return service.historico(id); }
    @GetMapping("/{id}/venda")
    public VendaResponse venda(@PathVariable Long id) {
        return vendaService.buscarPorVeiculo(id).orElse(null);
    }
    @PostMapping("/{id}/venda") @ResponseStatus(HttpStatus.CREATED)
    public VendaResponse registrarVenda(@PathVariable Long id, @Valid @RequestBody VendaRequest request) {
        return vendaService.registrar(id, request);
    }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public VeiculoResponse criar(@Valid @RequestBody VeiculoRequest request) { return service.criar(request); }
    @PutMapping("/{id}") public VeiculoResponse atualizar(@PathVariable Long id, @Valid @RequestBody VeiculoRequest request) {
        return service.atualizar(id, request);
    }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) { service.excluir(id); }
}
