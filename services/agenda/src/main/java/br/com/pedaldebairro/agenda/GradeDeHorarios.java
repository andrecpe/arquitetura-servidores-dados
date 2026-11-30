package br.com.pedaldebairro.agenda;

import jakarta.enterprise.context.ApplicationScoped;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.IntStream;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Horário de funcionamento da oficina, em blocos de 1 hora:
 * segunda a sexta das 8h às 18h, sábado das 8h às 13h, domingo fechado.
 */
@ApplicationScoped
public class GradeDeHorarios {

    private final int capacidade;

    public GradeDeHorarios(@ConfigProperty(name = "pedal.agenda.capacidade-por-horario", defaultValue = "2") int capacidade) {
        this.capacidade = capacidade;
    }

    /** Quantos atendimentos cabem no mesmo horário (um por mecânico). */
    public int capacidade() {
        return capacidade;
    }

    public List<LocalTime> horariosDo(LocalDate data) {
        DayOfWeek dia = data.getDayOfWeek();
        if (dia == DayOfWeek.SUNDAY) {
            return List.of();
        }
        int ultimaHora = dia == DayOfWeek.SATURDAY ? 12 : 17;
        return IntStream.rangeClosed(8, ultimaHora).mapToObj(h -> LocalTime.of(h, 0)).toList();
    }

    public boolean atende(LocalDate data, LocalTime hora) {
        return horariosDo(data).contains(hora);
    }
}
