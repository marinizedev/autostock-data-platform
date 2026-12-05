package br.com.marinize.gestaoestoqueveiculos.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "venda")
public class Venda extends EntidadeBase {

    @Column(name = "veiculo_id", nullable = false, unique = true)
    private Long veiculoId;

    @Column(name = "cliente_nome", nullable = false, length = 120)
    private String clienteNome;

    @Column(name = "valor_final", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorFinal;

    @Column(name = "data_venda", nullable = false)
    private LocalDate dataVenda;

    @Enumerated(EnumType.STRING)
    @Column(name = "forma_pagamento", nullable = false, length = 30)
    private FormaPagamento formaPagamento;

    @Column(nullable = false, length = 80)
    private String vendedor;

    @Column(length = 500)
    private String observacao;

    @Column(name = "registrado_em_epoch_ms", nullable = false)
    private Long registradoEmEpochMs;

    protected Venda() { }

    public Venda(Long veiculoId, String clienteNome, BigDecimal valorFinal, LocalDate dataVenda,
                 FormaPagamento formaPagamento, String vendedor, String observacao,
                 Long registradoEmEpochMs) {
        this.veiculoId = veiculoId;
        this.clienteNome = clienteNome;
        this.valorFinal = valorFinal;
        this.dataVenda = dataVenda;
        this.formaPagamento = formaPagamento;
        this.vendedor = vendedor;
        this.observacao = observacao;
        this.registradoEmEpochMs = registradoEmEpochMs;
    }

    public Long getVeiculoId() { return veiculoId; }
    public String getClienteNome() { return clienteNome; }
    public BigDecimal getValorFinal() { return valorFinal; }
    public LocalDate getDataVenda() { return dataVenda; }
    public FormaPagamento getFormaPagamento() { return formaPagamento; }
    public String getVendedor() { return vendedor; }
    public String getObservacao() { return observacao; }
    public Long getRegistradoEmEpochMs() { return registradoEmEpochMs; }
}
