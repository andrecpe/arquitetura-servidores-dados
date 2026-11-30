package br.com.pedaldebairro.ordens;

import br.com.pedaldebairro.comum.NaoEncontradoException;
import br.com.pedaldebairro.comum.RegraNegocioException;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.runtime.Startup;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Response;
import java.net.URI;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/** Ordens de serviço: abertura no balcão, avanço das etapas e acompanhamento pelo cliente. */
@Startup
@Path("/api/ordens")
public class OrdemResource {

    /** Abertura de uma ordem no balcão. */
    public record NovaOrdem(
            @NotBlank @Size(max = 100) String clienteNome,
            @NotBlank @Pattern(regexp = "[0-9() +-]{8,20}", message = "telefone inválido") String clienteTelefone,
            @NotBlank @Size(max = 100) String bicicleta,
            @NotBlank @Size(max = 1000) String problema,
            @FutureOrPresent LocalDate previsao) {
    }

    /** Avanço de etapa. */
    public record MudancaStatus(@NotNull StatusOrdem status, @Size(max = 300) String observacao, LocalDate previsao) {
    }

    /** Visão pública da ordem, sem dados de contato. */
    public record Acompanhamento(String codigo, String bicicleta, StatusOrdem status, LocalDate previsao,
                                 List<EventoOrdem> historico) {
    }

    private final MeterRegistry metricas;

    public OrdemResource(MeterRegistry metricas) {
        this.metricas = metricas;
        // Registra todas as etapas com zero, para o painel mostrar a série desde o início.
        for (StatusOrdem status : StatusOrdem.values()) {
            metricas.counter("pedal_ordens_etapas", "status", status.name());
        }
    }

    @GET
    public List<OrdemServico> listar(@QueryParam("status") StatusOrdem status) {
        return OrdemServico.porStatus(status);
    }

    @GET
    @Path("/{id}")
    public OrdemServico buscar(@PathParam("id") Long id) {
        return encontrar(id);
    }

    @POST
    @Transactional
    public Response abrir(@Valid NovaOrdem dados) {
        OrdemServico ordem = new OrdemServico();
        ordem.clienteNome = dados.clienteNome().trim();
        ordem.clienteTelefone = dados.clienteTelefone().replaceAll("[^0-9]", "");
        ordem.bicicleta = dados.bicicleta().trim();
        ordem.problema = dados.problema().trim();
        ordem.previsao = dados.previsao();
        ordem.persist();
        ordem.codigo = "PB-%04d".formatted(ordem.id);
        EventoOrdem.registrar(ordem.id, StatusOrdem.RECEBIDA, "Bicicleta recebida na oficina");
        contar(StatusOrdem.RECEBIDA);
        return Response.created(URI.create("/api/ordens/" + ordem.id)).entity(ordem).build();
    }

    @PATCH
    @Path("/{id}/status")
    @Transactional
    public OrdemServico avancar(@PathParam("id") Long id, @Valid MudancaStatus mudanca) {
        OrdemServico ordem = encontrar(id);
        if (!ordem.status.podeIrPara(mudanca.status())) {
            throw new RegraNegocioException("A ordem " + ordem.codigo + " está em " + ordem.status
                    + " e pode ir para: " + ordem.status.proximos());
        }
        ordem.status = mudanca.status();
        ordem.atualizadaEm = OffsetDateTime.now();
        if (mudanca.previsao() != null) {
            ordem.previsao = mudanca.previsao();
        }
        EventoOrdem.registrar(ordem.id, mudanca.status(), mudanca.observacao());
        contar(mudanca.status());
        return ordem;
    }

    /** Acompanhamento público: exige o código e os 4 últimos dígitos do telefone do cliente. */
    @GET
    @Path("/acompanhar/{codigo}")
    public Acompanhamento acompanhar(@PathParam("codigo") String codigo, @QueryParam("final") String finalTelefone) {
        OrdemServico ordem = OrdemServico.porCodigo(codigo)
                .filter(o -> o.pertenceAoTelefoneComFinal(finalTelefone))
                .orElseThrow(() -> new NaoEncontradoException("Nenhuma ordem encontrada com esse código e telefone"));
        return new Acompanhamento(ordem.codigo, ordem.bicicleta, ordem.status, ordem.previsao, EventoOrdem.daOrdem(ordem.id));
    }

    private void contar(StatusOrdem status) {
        metricas.counter("pedal_ordens_etapas", "status", status.name()).increment();
    }

    private static OrdemServico encontrar(Long id) {
        return OrdemServico.<OrdemServico>findByIdOptional(id)
                .orElseThrow(() -> new NaoEncontradoException("Ordem " + id + " não encontrada"));
    }
}
