package br.com.pedaldebairro.clientes;

import br.com.pedaldebairro.comum.NaoEncontradoException;
import br.com.pedaldebairro.comum.RegraNegocioException;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Response;
import java.net.URI;
import java.util.List;

/** Cadastro de clientes e de suas bicicletas. */
@Path("/api/clientes")
public class ClienteResource {

    /** Dados para cadastrar um cliente. */
    public record NovoCliente(
            @NotBlank @Size(max = 100) String nome,
            @NotBlank @Pattern(regexp = "[0-9() +-]{8,20}", message = "telefone inválido") String telefone,
            @Email @Size(max = 120) String email) {
    }

    /** Dados para cadastrar uma bicicleta. */
    public record NovaBicicleta(
            @NotBlank @Size(max = 40) String marca,
            @NotBlank @Size(max = 60) String modelo,
            @NotBlank @Pattern(regexp = "urbana|speed|mtb|infantil|eletrica|outra") String tipo,
            @Min(12) @Max(29) Integer aro,
            @Size(max = 30) String cor) {
    }

    /** Cliente com as bicicletas cadastradas. */
    public record ClienteDetalhe(Cliente cliente, List<Bicicleta> bicicletas) {
    }

    @GET
    public List<Cliente> listar(@QueryParam("busca") String busca) {
        return Cliente.buscar(busca);
    }

    @GET
    @Path("/{id}")
    public ClienteDetalhe detalhar(@PathParam("id") Long id) {
        return new ClienteDetalhe(encontrar(id), Bicicleta.doCliente(id));
    }

    @POST
    @Transactional
    public Response cadastrar(@Valid NovoCliente dados) {
        String telefone = dados.telefone().replaceAll("[^0-9]", "");
        if (Cliente.porTelefone(telefone).isPresent()) {
            throw new RegraNegocioException("Já existe um cliente com o telefone " + dados.telefone());
        }
        Cliente cliente = new Cliente();
        cliente.nome = dados.nome().trim();
        cliente.telefone = telefone;
        cliente.email = dados.email();
        cliente.persist();
        return Response.created(URI.create("/api/clientes/" + cliente.id)).entity(cliente).build();
    }

    @GET
    @Path("/{id}/bicicletas")
    public List<Bicicleta> bicicletas(@PathParam("id") Long id) {
        encontrar(id);
        return Bicicleta.doCliente(id);
    }

    @POST
    @Path("/{id}/bicicletas")
    @Transactional
    public Response cadastrarBicicleta(@PathParam("id") Long id, @Valid NovaBicicleta dados) {
        encontrar(id);
        Bicicleta bicicleta = new Bicicleta();
        bicicleta.clienteId = id;
        bicicleta.marca = dados.marca();
        bicicleta.modelo = dados.modelo();
        bicicleta.tipo = dados.tipo();
        bicicleta.aro = dados.aro();
        bicicleta.cor = dados.cor();
        bicicleta.persist();
        return Response.created(URI.create("/api/clientes/" + id + "/bicicletas/" + bicicleta.id)).entity(bicicleta).build();
    }

    private static Cliente encontrar(Long id) {
        return Cliente.<Cliente>findByIdOptional(id)
                .orElseThrow(() -> new NaoEncontradoException("Cliente " + id + " não encontrado"));
    }
}
