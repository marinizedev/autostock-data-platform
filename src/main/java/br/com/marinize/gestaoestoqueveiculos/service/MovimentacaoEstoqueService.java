package br.com.marinize.gestaoestoqueveiculos.service;

import br.com.marinize.gestaoestoqueveiculos.dto.MovimentacaoEstoqueResponse;
import br.com.marinize.gestaoestoqueveiculos.entity.MovimentacaoEstoque;
import br.com.marinize.gestaoestoqueveiculos.entity.StatusVeiculo;
import br.com.marinize.gestaoestoqueveiculos.repository.MovimentacaoEstoqueRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class MovimentacaoEstoqueService {

    private final MovimentacaoEstoqueRepository repository;

    public MovimentacaoEstoqueService(MovimentacaoEstoqueRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void registrar(Long veiculoId, StatusVeiculo anterior, StatusVeiculo novo, String motivo) {
        repository.save(new MovimentacaoEstoque(
                veiculoId, anterior, novo, motivo, atorAtual(), System.currentTimeMillis()));
    }

    @Transactional(readOnly = true)
    public List<MovimentacaoEstoqueResponse> listar(Long veiculoId) {
        return repository.findAllByVeiculoIdOrderByOcorridoEmEpochMsDescIdDesc(veiculoId).stream()
                .map(movimento -> new MovimentacaoEstoqueResponse(
                        movimento.getId(), movimento.getVeiculoId(), movimento.getStatusAnterior(),
                        movimento.getStatusNovo(), movimento.getMotivo(), movimento.getAtor(),
                        Instant.ofEpochMilli(movimento.getOcorridoEmEpochMs())))
                .toList();
    }

    private String atorAtual() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return "sistema";
        }
        return authentication.getName();
    }
}
