package br.com.marinize.gestaoestoqueveiculos.service;

import br.com.marinize.gestaoestoqueveiculos.dto.VeiculoRequest;
import br.com.marinize.gestaoestoqueveiculos.dto.VeiculoResponse;
import br.com.marinize.gestaoestoqueveiculos.dto.MovimentacaoEstoqueResponse;
import br.com.marinize.gestaoestoqueveiculos.entity.Modelo;
import br.com.marinize.gestaoestoqueveiculos.entity.StatusVeiculo;
import br.com.marinize.gestaoestoqueveiculos.entity.TipoVeiculo;
import br.com.marinize.gestaoestoqueveiculos.entity.Veiculo;
import br.com.marinize.gestaoestoqueveiculos.exception.RegraNegocioException;
import br.com.marinize.gestaoestoqueveiculos.exception.RecursoNaoEncontradoException;
import br.com.marinize.gestaoestoqueveiculos.repository.ModeloRepository;
import br.com.marinize.gestaoestoqueveiculos.repository.VeiculoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;
import java.time.LocalDate;

@Service
@Transactional
public class VeiculoService {
    private final VeiculoRepository veiculoRepository;
    private final ModeloRepository modeloRepository;
    private final AuditoriaService auditoriaService;
    private final MovimentacaoEstoqueService movimentacaoEstoqueService;
    public VeiculoService(VeiculoRepository veiculoRepository, ModeloRepository modeloRepository,
                          AuditoriaService auditoriaService,
                          MovimentacaoEstoqueService movimentacaoEstoqueService) {
        this.veiculoRepository = veiculoRepository;
        this.modeloRepository = modeloRepository;
        this.auditoriaService = auditoriaService;
        this.movimentacaoEstoqueService = movimentacaoEstoqueService;
    }
    @Transactional(readOnly = true)
    public List<VeiculoResponse> listar(String marca, String modelo, TipoVeiculo tipo, Integer ano, BigDecimal precoMin,
                                        BigDecimal precoMax, StatusVeiculo status) {
        if (precoMin != null && precoMax != null && precoMin.compareTo(precoMax) > 0) {
            throw new IllegalArgumentException("O preço mínimo não pode ser maior que o preço máximo.");
        }
        return veiculoRepository.buscarComFiltros(marca, modelo, tipo, ano, precoMin, precoMax, status)
                .stream().map(this::paraResposta).toList();
    }
    @Transactional(readOnly = true)
    public VeiculoResponse buscar(Long id) { return paraResposta(obterVeiculo(id)); }
    @Transactional(readOnly = true)
    public List<MovimentacaoEstoqueResponse> historico(Long id) {
        return movimentacaoEstoqueService.listar(id);
    }
    public VeiculoResponse criar(VeiculoRequest request) {
        if (request.status() != StatusVeiculo.DISPONIVEL) {
            throw new RegraNegocioException(
                "Um veículo novo deve entrar no estoque como disponível."
            );
        }

        Modelo modelo = obterModelo(request.modeloId());

        LocalDate dataEntrada = request.dataEntradaEstoque() != null
                ? request.dataEntradaEstoque()
                : LocalDate.now();

        Veiculo veiculo = new Veiculo(
                modelo,
                request.tipo(),
                request.anoFabricacao(),
                request.cor().trim(),
                request.preco(),
                request.quilometragem(),
                request.status(),
                dataEntrada,
                false
        );

        VeiculoResponse criado = paraResposta(veiculoRepository.save(veiculo));
        auditoriaService.registrar("VEICULO", criado.id(), "CRIADO", null, criado);
        movimentacaoEstoqueService.registrar(
                criado.id(),
                null,
                criado.status(),
                "Cadastro inicial no estoque"
        );
        return criado;
    }
    public VeiculoResponse atualizar(Long id, VeiculoRequest request) {
        Veiculo veiculo = obterVeiculo(id);
        if (veiculo.getStatus() != StatusVeiculo.DISPONIVEL) {
            throw new RegraNegocioException("Veículos vendidos ou descontinuados não podem ser editados por este fluxo.");
        }
        boolean mudouStatus = veiculo.getStatus() != request.status();
        if (request.status() == StatusVeiculo.VENDIDO) {
            throw new RegraNegocioException("Use o fluxo Registrar venda para concluir uma venda.");
        }
        String motivo = request.motivoStatus() == null ? "" : request.motivoStatus().trim();
        if (mudouStatus && motivo.isBlank()) {
            throw new IllegalArgumentException("Informe o motivo ao alterar a situação do veículo.");
        }
        VeiculoResponse antes = paraResposta(veiculo);
        veiculo.setModelo(obterModelo(request.modeloId()));
        veiculo.setTipo(request.tipo());
        veiculo.setAnoFabricacao(request.anoFabricacao());
        veiculo.setCor(request.cor().trim());
        veiculo.setPreco(request.preco());
        veiculo.setQuilometragem(request.quilometragem());
        veiculo.setStatus(request.status());
        VeiculoResponse atualizado = paraResposta(veiculoRepository.save(veiculo));
        auditoriaService.registrar("VEICULO", atualizado.id(), "ATUALIZADO", antes, atualizado);
        if (mudouStatus) {
            movimentacaoEstoqueService.registrar(id, antes.status(), atualizado.status(), motivo);
        }
        return atualizado;
    }
    public void excluir(Long id) {
        Veiculo veiculo = obterVeiculo(id);
        if (veiculo.getStatus() != StatusVeiculo.DISPONIVEL) {
            throw new RegraNegocioException("Veículos vendidos ou descontinuados não podem ser excluídos.");
        }
        VeiculoResponse antes = paraResposta(veiculo);
        veiculoRepository.delete(veiculo);
        auditoriaService.registrar("VEICULO", id, "EXCLUIDO", antes, null);
    }
    private Veiculo obterVeiculo(Long id) {
        return veiculoRepository.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Veículo não encontrado: " + id));
    }
    private Modelo obterModelo(Long id) {
        return modeloRepository.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Modelo não encontrado: " + id));
    }
    private VeiculoResponse paraResposta(Veiculo v) {
            return new VeiculoResponse(
                v.getId(),
                v.getModelo().getId(),
                v.getModelo().getNome(),
                v.getModelo().getMarca().getId(),
                v.getModelo().getMarca().getNome(),
                v.getTipo(),
                v.getAnoFabricacao(),
                v.getCor(),
                v.getPreco(),
                v.getQuilometragem(),
                v.getStatus(),
                v.getDataEntradaEstoque(),
                v.isEntradaDataEstimada()
            );
    }
}
