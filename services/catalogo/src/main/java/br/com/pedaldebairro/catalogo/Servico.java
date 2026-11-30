package br.com.pedaldebairro.catalogo;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.List;

/** Serviço oferecido pela oficina, com preço de referência. */
@Entity
@Table(name = "servico")
public class Servico extends PanacheEntityBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, length = 80)
    public String nome;

    @Column(nullable = false, length = 400)
    public String descricao;

    @Column(nullable = false, length = 30)
    public String categoria;

    @Column(nullable = false, precision = 10, scale = 2)
    public BigDecimal preco;

    @Column(name = "duracao_minutos", nullable = false)
    public int duracaoMinutos;

    @Column(nullable = false)
    public boolean ativo = true;

    public static List<Servico> ativos(String categoria) {
        if (categoria == null || categoria.isBlank()) {
            return list("ativo = true order by categoria, preco");
        }
        return list("ativo = true and categoria = ?1 order by preco", categoria);
    }
}
