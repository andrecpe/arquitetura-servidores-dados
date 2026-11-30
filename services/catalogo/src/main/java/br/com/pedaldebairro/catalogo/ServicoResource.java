package br.com.pedaldebairro.catalogo;

import br.com.pedaldebairro.comum.NaoEncontradoException;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Response;
import java.net.URI;
import java.util.Arrays;
import java.util.List;

/** Catálogo público de serviços da oficina. */
@Path("/api/catalogo/servicos")
public class ServicoResource {

    /** Lista os serviços ativos; aceita filtro por categoria ou por ids (ex.: {@code ?ids=1,3}). */
    @GET
    public List<Servico> listar(@QueryParam("categoria") String categoria, @QueryParam("ids") String ids) {
        if (ids != null && !ids.isBlank()) {
            return Servico.list("id in ?1 and ativo = true", converterIds(ids));
        }
        return Servico.ativos(categoria);
    }

    @GET
    @Path("/{id}")
    public Servico buscar(@PathParam("id") Long id) {
        return encontrar(id);
    }

    @POST
    @Transactional
    public Response criar(@Valid ServicoDto dto) {
        Servico servico = new Servico();
        dto.aplicarEm(servico);
        servico.persist();
        return Response.created(URI.create("/api/catalogo/servicos/" + servico.id)).entity(servico).build();
    }

    @PUT
    @Path("/{id}")
    @Transactional
    public Servico alterar(@PathParam("id") Long id, @Valid ServicoDto dto) {
        Servico servico = encontrar(id);
        dto.aplicarEm(servico);
        return servico;
    }

    /** Desativa o serviço (não apaga, para manter o histórico dos orçamentos). */
    @DELETE
    @Path("/{id}")
    @Transactional
    public Response desativar(@PathParam("id") Long id) {
        encontrar(id).ativo = false;
        return Response.noContent().build();
    }

    private static Servico encontrar(Long id) {
        return Servico.<Servico>findByIdOptional(id)
                .orElseThrow(() -> new NaoEncontradoException("Serviço " + id + " não encontrado"));
    }

    static List<Long> converterIds(String ids) {
        try {
            return Arrays.stream(ids.split(",")).map(String::trim).filter(s -> !s.isEmpty()).map(Long::valueOf).toList();
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Parâmetro ids inválido: use números separados por vírgula", e);
        }
    }
}
