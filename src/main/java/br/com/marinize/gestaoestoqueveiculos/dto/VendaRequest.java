package br.com.marinize.gestaoestoqueveiculos.dto;

import br.com.marinize.gestaoestoqueveiculos.entity.FormaPagamento;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record VendaRequest(
        @NotBlank(message = "Informe o nome do cliente.")
        @Size(max = 120, message = "O nome do cliente deve ter no máximo 120 caracteres.")
        String clienteNome,
        @NotNull(message = "Informe o valor final da venda.")
        @DecimalMin(value = "0.01", message = "O valor final deve ser maior que zero.")
        @Digits(integer = 10, fraction = 2, message = "O valor deve ter até 10 dígitos inteiros e 2 decimais.")
        BigDecimal valorFinal,
        @NotNull(message = "Informe a data da venda.")
        @PastOrPresent(message = "A data da venda não pode estar no futuro.")
        LocalDate dataVenda,
        @NotNull(message = "Selecione a forma de pagamento.")
        FormaPagamento formaPagamento,
        @Size(max = 500, message = "A observação deve ter no máximo 500 caracteres.")
        String observacao
) { }
