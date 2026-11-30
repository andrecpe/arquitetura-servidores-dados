package br.com.pedaldebairro.estoque;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.List;

/** Entrada ou saída de peças, para auditoria do estoque. */
@Entity
@Table(name = "movimentacao")
public class Movimentacao extends PanacheEntityBase {

    /** Sentido da movimentação. */
    public enum Tipo { ENTRADA, SAIDA }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "peca_id", nullable = false)
    public Long pecaId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    public Tipo tipo;

    @Column(nullable = false)
    public int quantidade;

    @Column(nullable = false, length = 200)
    public String motivo;

    @Column(name = "saldo_apos", nullable = false)
    public int saldoApos;

    @Column(nullable = false)
    public OffsetDateTime momento = OffsetDateTime.now();

    public static List<Movimentacao> daPeca(Long pecaId) {
        return list("pecaId = ?1 order by momento desc, id desc", pecaId);
    }
}
