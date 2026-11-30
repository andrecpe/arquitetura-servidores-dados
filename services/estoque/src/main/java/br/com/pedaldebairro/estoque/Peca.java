package br.com.pedaldebairro.estoque;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.List;

/** Peça ou insumo em estoque. */
@Entity
@Table(name = "peca")
public class Peca extends PanacheEntityBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, unique = true, length = 30)
    public String sku;

    @Column(nullable = false, length = 100)
    public String nome;

    @Column(nullable = false, length = 30)
    public String categoria;

    @Column(nullable = false)
    public int quantidade;

    /** Abaixo deste número a peça entra na lista de reposição. */
    @Column(nullable = false)
    public int minimo;

    @Column(name = "preco_unitario", nullable = false, precision = 10, scale = 2)
    public BigDecimal precoUnitario;

    public boolean precisaRepor() {
        return quantidade <= minimo;
    }

    public static List<Peca> buscar(String termo) {
        if (termo == null || termo.isBlank()) {
            return list("order by categoria, nome");
        }
        String like = "%" + termo.toLowerCase() + "%";
        return list("lower(nome) like ?1 or lower(sku) like ?1 order by nome", like);
    }

    public static List<Peca> abaixoDoMinimo() {
        return list("quantidade <= minimo order by (minimo - quantidade) desc, nome");
    }
}
