package br.com.marinize.gestaoestoqueveiculos.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "auditoria_evento")
public class AuditoriaEvento extends EntidadeBase {

    @Column(nullable = false, length = 20)
    private String entidade;

    @Column(name = "registro_id", nullable = false)
    private Long registroId;

    @Column(nullable = false, length = 20)
    private String acao;

    @Column(nullable = false, length = 80)
    private String ator;

    @Column(name = "antes_json", length = 4000)
    private String antesJson;

    @Column(name = "depois_json", length = 4000)
    private String depoisJson;

    @Column(name = "ocorrido_em_epoch_ms", nullable = false)
    private Long ocorridoEmEpochMs;

    protected AuditoriaEvento() { }

    public AuditoriaEvento(String entidade, Long registroId, String acao, String ator,
                           String antesJson, String depoisJson, Long ocorridoEmEpochMs) {
        this.entidade = entidade;
        this.registroId = registroId;
        this.acao = acao;
        this.ator = ator;
        this.antesJson = antesJson;
        this.depoisJson = depoisJson;
        this.ocorridoEmEpochMs = ocorridoEmEpochMs;
    }

    public String getEntidade() { return entidade; }
    public Long getRegistroId() { return registroId; }
    public String getAcao() { return acao; }
    public String getAtor() { return ator; }
    public String getAntesJson() { return antesJson; }
    public String getDepoisJson() { return depoisJson; }
    public Long getOcorridoEmEpochMs() { return ocorridoEmEpochMs; }
}
