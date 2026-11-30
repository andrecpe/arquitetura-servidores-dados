package br.com.pedaldebairro.agenda;

import br.com.pedaldebairro.comum.NaoEncontradoException;
import br.com.pedaldebairro.comum.RegraNegocioException;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.runtime.Startup;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Response;
import java.net.URI;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Agenda da oficina: horários livres e reservas. */
@Startup
@Path("/api/agenda")
public class AgendaResource {

    /** Um horário do dia e quantas vagas ainda há nele. */
    public record Horario(LocalTime hora, int vagas) {
    }

    /** Disponibilidade de um dia. */
    public record Disponibilidade(LocalDate data, boolean aberto, List<Horario> horarios) {
    }

    /** Pedido de reserva. */
    public record NovoAgendamento(
            @NotNull LocalDate data,
            @NotNull LocalTime hora,
            @NotBlank @Size(max = 100) String nome,
            @NotBlank @Pattern(regexp = "[0-9() +-]{8,20}", message = "telefone inválido") String telefone,
            @NotBlank @Size(max = 80) String servico) {
    }

    private static final int DIAS_DE_ANTECEDENCIA_MAXIMA = 60;

    private final GradeDeHorarios grade;
    private final Clock relogio;
    private final Counter criados;

    public AgendaResource(GradeDeHorarios grade, Clock relogio, MeterRegistry metricas) {
        this.grade = grade;
        this.relogio = relogio;
        this.criados = Counter.builder("pedal_agendamentos_criados")
                .description("Horários reservados pelo site")
                .register(metricas);
    }

    @GET
    @Path("/disponibilidade")
    public Disponibilidade disponibilidade(@QueryParam("data") String dataTexto) {
        LocalDate data = converterData(dataTexto);
        List<LocalTime> horarios = grade.horariosDo(data);
        Map<LocalTime, Long> ocupados = Agendamento.doDia(data).stream()
                .collect(Collectors.groupingBy(a -> a.hora, Collectors.counting()));
        LocalDateTime agora = LocalDateTime.now(relogio);
        List<Horario> livres = horarios.stream()
                .filter(h -> LocalDateTime.of(data, h).isAfter(agora))
                .map(h -> new Horario(h, grade.capacidade() - ocupados.getOrDefault(h, 0L).intValue()))
                .toList();
        return new Disponibilidade(data, !horarios.isEmpty(), livres);
    }

    @GET
    @Path("/agendamentos")
    public List<Agendamento> doDia(@QueryParam("data") String dataTexto) {
        return Agendamento.doDia(converterData(dataTexto));
    }

    @POST
    @Path("/agendamentos")
    @Transactional
    public Response agendar(@Valid NovoAgendamento pedido) {
        validarData(pedido.data(), pedido.hora());
        // Trava as reservas do mesmo horário para que duas pessoas não peguem a última vaga juntas.
        Agendamento.find("data = ?1 and hora = ?2", pedido.data(), pedido.hora())
                .withLock(LockModeType.PESSIMISTIC_WRITE).list();
        if (Agendamento.ocupacao(pedido.data(), pedido.hora()) >= grade.capacidade()) {
            throw new RegraNegocioException("O horário das " + pedido.hora() + " já está lotado");
        }
        Agendamento agendamento = new Agendamento();
        agendamento.data = pedido.data();
        agendamento.hora = pedido.hora();
        agendamento.nome = pedido.nome().trim();
        agendamento.telefone = pedido.telefone().replaceAll("[^0-9]", "");
        agendamento.servico = pedido.servico();
        agendamento.persist();
        criados.increment();
        return Response.created(URI.create("/api/agenda/agendamentos/" + agendamento.id)).entity(agendamento).build();
    }

    @DELETE
    @Path("/agendamentos/{id}")
    @Transactional
    public Response cancelar(@PathParam("id") Long id) {
        if (!Agendamento.deleteById(id)) {
            throw new NaoEncontradoException("Agendamento " + id + " não encontrado");
        }
        return Response.noContent().build();
    }

    private void validarData(LocalDate data, LocalTime hora) {
        if (!grade.atende(data, hora)) {
            throw new IllegalArgumentException("A oficina não atende em " + data + " às " + hora);
        }
        LocalDateTime agora = LocalDateTime.now(relogio);
        if (!LocalDateTime.of(data, hora).isAfter(agora)) {
            throw new RegraNegocioException("Escolha um horário futuro");
        }
        if (data.isAfter(agora.toLocalDate().plusDays(DIAS_DE_ANTECEDENCIA_MAXIMA))) {
            throw new RegraNegocioException("Agendamentos só até " + DIAS_DE_ANTECEDENCIA_MAXIMA + " dias à frente");
        }
    }

    private static LocalDate converterData(String texto) {
        return parse(texto, LocalDate::parse);
    }

    private static <T> T parse(String texto, Function<String, T> conversor) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("Informe a data no formato AAAA-MM-DD");
        }
        try {
            return conversor.apply(texto);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Data inválida: " + texto, e);
        }
    }
}
