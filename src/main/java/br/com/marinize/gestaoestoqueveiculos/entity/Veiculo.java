package br.com.marinize.gestaoestoqueveiculos.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "veiculo")
public class Veiculo extends EntidadeBase {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "modelo_id", nullable = false, foreignKey = @ForeignKey(name = "fk_veiculo_modelo"))
    private Modelo modelo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoVeiculo tipo;

    @Column(name = "ano_fabricacao", nullable = false)
    private Integer anoFabricacao;

    @Column(nullable = false, length = 50)
    private String cor;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal preco;

    @Column(nullable = false)
    private Integer quilometragem;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusVeiculo status;

    @Column(name = "data_entrada_estoque", nullable = false)
    private LocalDate dataEntradaEstoque;

    @Column(name = "entrada_data_estimada", nullable = false)
    private boolean entradaDataEstimada;

    protected Veiculo() { }

    public Veiculo(Modelo modelo, TipoVeiculo tipo, Integer anoFabricacao, String cor, BigDecimal preco,
                   Integer quilometragem, StatusVeiculo status,
                   LocalDate dataEntradaEstoque, boolean entradaDataEstimada) {
        this.modelo = modelo;
        this.tipo = tipo;
        this.anoFabricacao = anoFabricacao;
        this.cor = cor;
        this.preco = preco;
        this.quilometragem = quilometragem;
        this.status = status;
        this.dataEntradaEstoque = dataEntradaEstoque;
        this.entradaDataEstimada = entradaDataEstimada;
    }

    public Veiculo(Modelo modelo, TipoVeiculo tipo, Integer anoFabricacao, String cor, BigDecimal preco,
                   Integer quilometragem, StatusVeiculo status) {
        this(
            modelo,
            tipo,
            anoFabricacao,
            cor,
            preco,
            quilometragem,
            status,
            LocalDate.now(),
            true
        );
    }

    public Modelo getModelo() { return modelo; }
    public void setModelo(Modelo modelo) { this.modelo = modelo; }
    public TipoVeiculo getTipo() { return tipo; }
    public void setTipo(TipoVeiculo tipo) { this.tipo = tipo; }
    public Integer getAnoFabricacao() { return anoFabricacao; }
    public void setAnoFabricacao(Integer anoFabricacao) { this.anoFabricacao = anoFabricacao; }
    public String getCor() { return cor; }
    public void setCor(String cor) { this.cor = cor; }
    public BigDecimal getPreco() { return preco; }
    public void setPreco(BigDecimal preco) { this.preco = preco; }
    public Integer getQuilometragem() { return quilometragem; }
    public void setQuilometragem(Integer quilometragem) { this.quilometragem = quilometragem; }
    public StatusVeiculo getStatus() { return status; }
    public void setStatus(StatusVeiculo status) { this.status = status; }
    public LocalDate getDataEntradaEstoque() { return dataEntradaEstoque; }
    public boolean isEntradaDataEstimada() { return entradaDataEstimada; }
}
