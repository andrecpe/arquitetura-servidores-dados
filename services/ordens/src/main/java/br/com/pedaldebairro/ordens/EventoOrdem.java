package br.com.pedaldebairro.ordens;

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

/** Registro de cada mudança de etapa de uma ordem (linha do tempo do reparo). */
@Entity
@Table(name = "evento_ordem")
public class EventoOrdem extends PanacheEntityBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "ordem_id", nullable = false)
    public Long ordemId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    public StatusOrdem status;

    @Column(length = 300)
    public String observacao;

    @Column(nullable = false)
    public OffsetDateTime momento = OffsetDateTime.now();

    public static EventoOrdem registrar(Long ordemId, StatusOrdem status, String observacao) {
        EventoOrdem evento = new EventoOrdem();
        evento.ordemId = ordemId;
        evento.status = status;
        evento.observacao = observacao;
        evento.persist();
        return evento;
    }

    public static List<EventoOrdem> daOrdem(Long ordemId) {
        return list("ordemId = ?1 order by momento, id", ordemId);
    }
}
