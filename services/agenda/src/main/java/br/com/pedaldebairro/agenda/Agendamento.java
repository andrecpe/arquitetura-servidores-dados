package br.com.pedaldebairro.agenda;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;

/** Horário reservado para deixar a bicicleta na oficina. */
@Entity
@Table(name = "agendamento")
public class Agendamento extends PanacheEntityBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false)
    public LocalDate data;

    @Column(nullable = false)
    public LocalTime hora;

    @Column(nullable = false, length = 100)
    public String nome;

    @Column(nullable = false, length = 20)
    public String telefone;

    @Column(nullable = false, length = 80)
    public String servico;

    @Column(name = "criado_em", nullable = false)
    public OffsetDateTime criadoEm = OffsetDateTime.now();

    public static List<Agendamento> doDia(LocalDate data) {
        return list("data = ?1 order by hora, id", data);
    }

    public static long ocupacao(LocalDate data, LocalTime hora) {
        return count("data = ?1 and hora = ?2", data, hora);
    }
}
