package br.com.pedaldebairro.catalogo;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Dados aceitos para criar ou alterar um serviço. */
public record ServicoDto(
        @NotBlank @Size(max = 80) String nome,
        @NotBlank @Size(max = 400) String descricao,
        @NotBlank @Size(max = 30) String categoria,
        @NotNull @DecimalMin("0.00") BigDecimal preco,
        @Min(5) @Max(480) int duracaoMinutos) {

    void aplicarEm(Servico servico) {
        servico.nome = nome;
        servico.descricao = descricao;
        servico.categoria = categoria;
        servico.preco = preco;
        servico.duracaoMinutos = duracaoMinutos;
    }
}
