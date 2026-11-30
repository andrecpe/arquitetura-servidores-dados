package br.com.pedaldebairro.estoque;

import br.com.pedaldebairro.comum.NaoEncontradoException;
import br.com.pedaldebairro.comum.RegraNegocioException;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Response;
import java.math.BigDecimal;
import java.net.URI;
import java.util.List;

/** Estoque de peças: consulta, entradas, saídas e alertas de reposição. */
@Path("/api/estoque")
public class EstoqueResource {

    /** Cadastro de uma peça nova. */
    public record NovaPeca(
            @NotBlank @Pattern(regexp = "[A-Z0-9-]{3,30}", message = "use letras maiúsculas, números e hífen") String sku,
            @NotBlank @Size(max = 100) String nome,
            @NotBlank @Size(max = 30) String categoria,
            @Min(0) int quantidade,
            @Min(0) int minimo,
            @NotNull @DecimalMin("0.00") BigDecimal precoUnitario) {
    }

    /** Entrada (compra) ou saída (uso em reparo) de peças. */
    public record NovaMovimentacao(
            @NotNull Movimentacao.Tipo tipo,
            @Min(1) @Max(1000) int quantidade,
            @NotBlank @Size(max = 200) String motivo) {
    }

    @GET
    @Path("/pecas")
    public List<Peca> listar(@QueryParam("busca") String busca) {
        return Peca.buscar(busca);
    }

    @GET
    @Path("/pecas/{id}")
    public Peca buscar(@PathParam("id") Long id) {
        return encontrar(id, LockModeType.NONE);
    }

    @POST
    @Path("/pecas")
    @Transactional
    public Response cadastrar(@Valid NovaPeca dados) {
        if (Peca.count("sku", dados.sku()) > 0) {
            throw new RegraNegocioException("Já existe uma peça com o SKU " + dados.sku());
        }
        Peca peca = new Peca();
        peca.sku = dados.sku();
        peca.nome = dados.nome();
        peca.categoria = dados.categoria();
        peca.quantidade = dados.quantidade();
        peca.minimo = dados.minimo();
        peca.precoUnitario = dados.precoUnitario();
        peca.persist();
        return Response.created(URI.create("/api/estoque/pecas/" + peca.id)).entity(peca).build();
    }

    @GET
    @Path("/pecas/{id}/movimentacoes")
    public List<Movimentacao> movimentacoes(@PathParam("id") Long id) {
        encontrar(id, LockModeType.NONE);
        return Movimentacao.daPeca(id);
    }

    /** Registra a movimentação travando a linha da peça, para o saldo nunca ficar negativo. */
    @POST
    @Path("/pecas/{id}/movimentacoes")
    @Transactional
    public Response movimentar(@PathParam("id") Long id, @Valid NovaMovimentacao dados) {
        Peca peca = encontrar(id, LockModeType.PESSIMISTIC_WRITE);
        int delta = dados.tipo() == Movimentacao.Tipo.ENTRADA ? dados.quantidade() : -dados.quantidade();
        if (peca.quantidade + delta < 0) {
            throw new RegraNegocioException("Estoque insuficiente de " + peca.nome + ": há " + peca.quantidade);
        }
        peca.quantidade += delta;
        Movimentacao mov = new Movimentacao();
        mov.pecaId = id;
        mov.tipo = dados.tipo();
        mov.quantidade = dados.quantidade();
        mov.motivo = dados.motivo();
        mov.saldoApos = peca.quantidade;
        mov.persist();
        return Response.status(Response.Status.CREATED).entity(mov).build();
    }

    @GET
    @Path("/alertas")
    public List<Peca> alertas() {
        return Peca.abaixoDoMinimo();
    }

    private static Peca encontrar(Long id, LockModeType trava) {
        Peca peca = Peca.findById(id, trava);
        if (peca == null) {
            throw new NaoEncontradoException("Peça " + id + " não encontrada");
        }
        return peca;
    }
}
