package br.com.pedaldebairro.orcamentos;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.QueryParam;
import java.math.BigDecimal;
import java.util.List;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

/** Cliente REST do microsserviço de catálogo (chamada serviço a serviço pela rede interna). */
@RegisterRestClient(configKey = "catalogo")
@Path("/api/catalogo/servicos")
public interface CatalogoClient {

    /** Serviço como o catálogo devolve; só os campos usados aqui. */
    record ServicoCatalogo(Long id, String nome, BigDecimal preco) {
    }

    @GET
    List<ServicoCatalogo> porIds(@QueryParam("ids") String ids);
}
