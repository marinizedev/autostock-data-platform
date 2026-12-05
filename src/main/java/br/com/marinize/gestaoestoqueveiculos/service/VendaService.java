package br.com.marinize.gestaoestoqueveiculos.service;

import br.com.marinize.gestaoestoqueveiculos.dto.VendaRequest;
import br.com.marinize.gestaoestoqueveiculos.dto.VendaResponse;
import br.com.marinize.gestaoestoqueveiculos.dto.VeiculoResponse;
import br.com.marinize.gestaoestoqueveiculos.entity.StatusVeiculo;
import br.com.marinize.gestaoestoqueveiculos.entity.Veiculo;
import br.com.marinize.gestaoestoqueveiculos.entity.Venda;
import br.com.marinize.gestaoestoqueveiculos.exception.RegraNegocioException;
import br.com.marinize.gestaoestoqueveiculos.exception.RecursoNaoEncontradoException;
import br.com.marinize.gestaoestoqueveiculos.repository.VeiculoRepository;
import br.com.marinize.gestaoestoqueveiculos.repository.VendaRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Service
@Transactional
public class VendaService {

    private final VeiculoRepository veiculoRepository;
    private final VendaRepository vendaRepository;
    private final AuditoriaService auditoriaService;
    private final MovimentacaoEstoqueService movimentacaoEstoqueService;

    public VendaService(VeiculoRepository veiculoRepository, VendaRepository vendaRepository,
                        AuditoriaService auditoriaService,
                        MovimentacaoEstoqueService movimentacaoEstoqueService) {
        this.veiculoRepository = veiculoRepository;
        this.vendaRepository = vendaRepository;
        this.auditoriaService = auditoriaService;
        this.movimentacaoEstoqueService = movimentacaoEstoqueService;
    }

    public VendaResponse registrar(Long veiculoId, VendaRequest request) {
        Veiculo veiculo = veiculoRepository.findById(veiculoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Veículo não encontrado: " + veiculoId));
        if (veiculo.getStatus() != StatusVeiculo.DISPONIVEL) {
            throw new RegraNegocioException("Só é possível registrar a venda de um veículo disponível.");
        }

        VeiculoResponse antes = paraResposta(veiculo);
        String vendedor = usuarioAtual();
        String observacao = request.observacao() == null || request.observacao().isBlank()
                ? null : request.observacao().trim();
        veiculo.setStatus(StatusVeiculo.VENDIDO);
        VeiculoResponse depois = paraResposta(veiculoRepository.save(veiculo));

        Venda venda = vendaRepository.save(new Venda(
                veiculoId,
                request.clienteNome().trim(),
                request.valorFinal(),
                request.dataVenda(),
                request.formaPagamento(),
                vendedor,
                observacao,
                System.currentTimeMillis()));
        VendaResponse response = paraResposta(venda);

        auditoriaService.registrar("VEICULO", veiculoId, "VENDA_REGISTRADA", antes, depois);
        auditoriaService.registrar("VENDA", venda.getId(), "CRIADA", null, response);
        movimentacaoEstoqueService.registrar(veiculoId, StatusVeiculo.DISPONIVEL,
                StatusVeiculo.VENDIDO, "Venda registrada");
        return response;
    }

    @Transactional(readOnly = true)
    public Optional<VendaResponse> buscarPorVeiculo(Long veiculoId) {
        if (!veiculoRepository.existsById(veiculoId)) {
            throw new RecursoNaoEncontradoException("Veículo não encontrado: " + veiculoId);
        }
        return vendaRepository.findByVeiculoId(veiculoId).map(this::paraResposta);
    }

    private String usuarioAtual() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return "sistema";
        }
        return authentication.getName();
    }

    private VendaResponse paraResposta(Venda venda) {
        return new VendaResponse(venda.getId(), venda.getVeiculoId(), venda.getClienteNome(),
                venda.getValorFinal(), venda.getDataVenda(), venda.getFormaPagamento(),
                venda.getVendedor(), venda.getObservacao(),
                Instant.ofEpochMilli(venda.getRegistradoEmEpochMs()));
    }

    private VeiculoResponse paraResposta(Veiculo veiculo) {
        return new VeiculoResponse(veiculo.getId(), veiculo.getModelo().getId(), veiculo.getModelo().getNome(),
                veiculo.getModelo().getMarca().getId(), veiculo.getModelo().getMarca().getNome(),
                veiculo.getTipo(), veiculo.getAnoFabricacao(), veiculo.getCor(), veiculo.getPreco(),
                veiculo.getQuilometragem(), veiculo.getStatus());
    }
}
