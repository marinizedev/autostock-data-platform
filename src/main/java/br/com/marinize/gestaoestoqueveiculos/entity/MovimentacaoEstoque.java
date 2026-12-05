package br.com.marinize.gestaoestoqueveiculos.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity
@Table(name = "movimentacao_estoque")
public class MovimentacaoEstoque extends EntidadeBase {

    @Column(name = "veiculo_id", nullable = false)
    private Long veiculoId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_anterior", length = 20)
    private StatusVeiculo statusAnterior;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_novo", nullable = false, length = 20)
    private StatusVeiculo statusNovo;

    @Column(nullable = false, length = 250)
    private String motivo;

    @Column(nullable = false, length = 80)
    private String ator;

    @Column(name = "ocorrido_em_epoch_ms", nullable = false)
    private Long ocorridoEmEpochMs;

    protected MovimentacaoEstoque() { }

    public MovimentacaoEstoque(Long veiculoId, StatusVeiculo statusAnterior, StatusVeiculo statusNovo,
                               String motivo, String ator, Long ocorridoEmEpochMs) {
        this.veiculoId = veiculoId;
        this.statusAnterior = statusAnterior;
        this.statusNovo = statusNovo;
        this.motivo = motivo;
        this.ator = ator;
        this.ocorridoEmEpochMs = ocorridoEmEpochMs;
    }

    public Long getVeiculoId() { return veiculoId; }
    public StatusVeiculo getStatusAnterior() { return statusAnterior; }
    public StatusVeiculo getStatusNovo() { return statusNovo; }
    public String getMotivo() { return motivo; }
    public String getAtor() { return ator; }
    public Long getOcorridoEmEpochMs() { return ocorridoEmEpochMs; }
}
