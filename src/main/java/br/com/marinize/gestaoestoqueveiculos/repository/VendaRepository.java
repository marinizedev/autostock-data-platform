package br.com.marinize.gestaoestoqueveiculos.repository;

import br.com.marinize.gestaoestoqueveiculos.entity.Venda;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VendaRepository extends JpaRepository<Venda, Long> {
    Optional<Venda> findByVeiculoId(Long veiculoId);
}
