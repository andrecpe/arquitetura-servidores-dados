package br.com.pedaldebairro.orcamentos;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/** Pedido de orçamento feito pelo site. */
@Entity
@Table(name = "orcamento")
public class Orcamento extends PanacheEntityBase {

    /** Situação do pedido. */
    public enum Status { NOVO, RESPONDIDO, APROVADO, RECUSADO }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, length = 100)
    public String nome;

    @Column(nullable = false, length = 120)
    public String contato;

    @Column(nullable = false, length = 100)
    public String bicicleta;

    @Column(nullable = false, length = 1000)
    public String descricao;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "orcamento_servico", joinColumns = @JoinColumn(name = "orcamento_id"))
    @Column(name = "servico_id")
    public List<Long> servicosIds = new ArrayList<>();

    /** Soma dos preços de referência do catálogo; nulo quando o catálogo não respondeu. */
    @Column(name = "valor_estimado", precision = 10, scale = 2)
    public BigDecimal valorEstimado;

    @Column(name = "valor_final", precision = 10, scale = 2)
    public BigDecimal valorFinal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    public Status status = Status.NOVO;

    @Column(name = "criado_em", nullable = false)
    public OffsetDateTime criadoEm = OffsetDateTime.now();

    public static List<Orcamento> porStatus(Status status) {
        if (status == null) {
            return list("order by criadoEm desc");
        }
        return list("status = ?1 order by criadoEm desc", status);
    }
}
