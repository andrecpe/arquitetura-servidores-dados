package br.com.pedaldebairro.orcamentos;

import br.com.pedaldebairro.comum.NaoEncontradoException;
import br.com.pedaldebairro.comum.RegraNegocioException;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.runtime.Startup;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Response;
import java.math.BigDecimal;
import java.net.URI;
import java.util.List;

/** Pedidos de orçamento: o site cria, a oficina responde e o cliente aprova ou recusa. */
@Startup
@Path("/api/orcamentos")
public class OrcamentoResource {

    /** Pedido enviado pelo formulário do site. */
    public record NovoOrcamento(
            @NotBlank @Size(max = 100) String nome,
            @NotBlank @Size(max = 120) String contato,
            @NotBlank @Size(max = 100) String bicicleta,
            @NotBlank @Size(max = 1000) String descricao,
            @Size(max = 10) List<Long> servicosIds) {
    }

    /** Mudança de situação feita pela oficina. */
    public record MudancaStatus(@NotNull Orcamento.Status status, @DecimalMin("0.00") BigDecimal valorFinal) {
    }

    private final EstimadorDePreco estimador;
    private final Counter criados;
    private final MeterRegistry metricas;

    public OrcamentoResource(EstimadorDePreco estimador, MeterRegistry metricas) {
        this.estimador = estimador;
        this.metricas = metricas;
        this.criados = Counter.builder("pedal_orcamentos_criados")
                .description("Pedidos de orçamento recebidos pelo site")
                .register(metricas);
        for (Orcamento.Status status : Orcamento.Status.values()) {
            metricas.counter("pedal_orcamentos_status", "status", status.name());
        }
    }

    @GET
    public List<Orcamento> listar(@QueryParam("status") Orcamento.Status status) {
        return Orcamento.porStatus(status);
    }

    @GET
    @Path("/{id}")
    public Orcamento buscar(@PathParam("id") Long id) {
        return encontrar(id);
    }

    @POST
    @Transactional
    public Response criar(@Valid NovoOrcamento pedido) {
        Orcamento orcamento = new Orcamento();
        orcamento.nome = pedido.nome().trim();
        orcamento.contato = pedido.contato().trim();
        orcamento.bicicleta = pedido.bicicleta().trim();
        orcamento.descricao = pedido.descricao().trim();
        if (pedido.servicosIds() != null) {
            orcamento.servicosIds.addAll(pedido.servicosIds().stream().distinct().toList());
        }
        orcamento.valorEstimado = estimador.estimar(orcamento.servicosIds).orElse(null);
        orcamento.persist();
        criados.increment();
        return Response.created(URI.create("/api/orcamentos/" + orcamento.id)).entity(orcamento).build();
    }

    @PATCH
    @Path("/{id}/status")
    @Transactional
    public Orcamento mudarStatus(@PathParam("id") Long id, @Valid MudancaStatus mudanca) {
        Orcamento orcamento = encontrar(id);
        validarTransicao(orcamento.status, mudanca.status());
        if (mudanca.status() == Orcamento.Status.RESPONDIDO) {
            if (mudanca.valorFinal() == null) {
                throw new IllegalArgumentException("Informe o valorFinal ao responder o orçamento");
            }
            orcamento.valorFinal = mudanca.valorFinal();
        }
        orcamento.status = mudanca.status();
        metricas.counter("pedal_orcamentos_status", "status", mudanca.status().name()).increment();
        return orcamento;
    }

    /** NOVO → RESPONDIDO → APROVADO ou RECUSADO; NOVO também pode ser recusado direto. */
    static void validarTransicao(Orcamento.Status atual, Orcamento.Status nova) {
        boolean permitida = switch (atual) {
            case NOVO -> nova == Orcamento.Status.RESPONDIDO || nova == Orcamento.Status.RECUSADO;
            case RESPONDIDO -> nova == Orcamento.Status.APROVADO || nova == Orcamento.Status.RECUSADO;
            case APROVADO, RECUSADO -> false;
        };
        if (!permitida) {
            throw new RegraNegocioException("Não é possível passar o orçamento de " + atual + " para " + nova);
        }
    }

    private static Orcamento encontrar(Long id) {
        return Orcamento.<Orcamento>findByIdOptional(id)
                .orElseThrow(() -> new NaoEncontradoException("Orçamento " + id + " não encontrado"));
    }
}
