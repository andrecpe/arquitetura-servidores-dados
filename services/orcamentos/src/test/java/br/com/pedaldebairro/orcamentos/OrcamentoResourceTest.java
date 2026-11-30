package br.com.pedaldebairro.orcamentos;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import br.com.pedaldebairro.comum.RegraNegocioException;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.ws.rs.ProcessingException;
import java.math.BigDecimal;
import java.util.List;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.junit.jupiter.api.Test;

@QuarkusTest
class OrcamentoResourceTest {

    private static final String BASE = "/api/orcamentos";
    private static final String PEDIDO = """
            {"nome":"Ana","contato":"ana@exemplo.test","bicicleta":"Sense Move","descricao":"Pneu furado","servicosIds":[3,5,3]}
            """;

    @InjectMock
    @RestClient
    CatalogoClient catalogo;

    @Test
    void criaOrcamentoComEstimativaDoCatalogo() {
        when(catalogo.porIds("3,5")).thenReturn(List.of(
                new CatalogoClient.ServicoCatalogo(3L, "Troca de câmara", new BigDecimal("35.00")),
                new CatalogoClient.ServicoCatalogo(5L, "Regulagem de freios", new BigDecimal("45.00"))));

        given().contentType(ContentType.JSON).body(PEDIDO)
                .when().post(BASE)
                .then().statusCode(201)
                .body("status", equalTo("NOVO"))
                .body("servicosIds.size()", equalTo(2))
                .body("valorEstimado", equalTo(80.0f));
    }

    @Test
    void aceitaOrcamentoMesmoComCatalogoForaDoAr() {
        when(catalogo.porIds(anyString())).thenThrow(new ProcessingException("catálogo fora do ar"));

        given().contentType(ContentType.JSON).body(PEDIDO)
                .when().post(BASE)
                .then().statusCode(201)
                .body("valorEstimado", nullValue());
    }

    @Test
    void semServicosNaoHaEstimativa() {
        given().contentType(ContentType.JSON)
                .body("{\"nome\":\"Leo\",\"contato\":\"11 95555-0000\",\"bicicleta\":\"BMX\",\"descricao\":\"Barulho no pedal\"}")
                .when().post(BASE)
                .then().statusCode(201).body("valorEstimado", nullValue());
    }

    @Test
    void validaPedido() {
        given().contentType(ContentType.JSON).body("{\"nome\":\"\"}")
                .when().post(BASE)
                .then().statusCode(400);
    }

    @Test
    void listaPorStatus() {
        given().queryParam("status", "NOVO").when().get(BASE)
                .then().statusCode(200).body("status", everyItem(equalTo("NOVO")));
    }

    @Test
    void fluxoCompletoDeStatus() {
        given().contentType(ContentType.JSON).body("{\"status\":\"RESPONDIDO\",\"valorFinal\":110.00}")
                .when().patch(BASE + "/2/status")
                .then().statusCode(200).body("status", equalTo("RESPONDIDO")).body("valorFinal", equalTo(110.0f));
        given().contentType(ContentType.JSON).body("{\"status\":\"APROVADO\"}")
                .when().patch(BASE + "/2/status")
                .then().statusCode(200).body("status", equalTo("APROVADO"));
        given().contentType(ContentType.JSON).body("{\"status\":\"RECUSADO\"}")
                .when().patch(BASE + "/2/status")
                .then().statusCode(409).body("mensagem", containsString("APROVADO"));
        given().when().get("/q/metrics").then().body(containsString("pedal_orcamentos_status_total"));
    }

    @Test
    void responderExigeValorFinal() {
        given().contentType(ContentType.JSON).body("{\"status\":\"RESPONDIDO\"}")
                .when().patch(BASE + "/1/status")
                .then().statusCode(400);
    }

    @Test
    void orcamentoInexistente() {
        given().when().get(BASE + "/999").then().statusCode(404);
        given().when().get(BASE + "/1").then().statusCode(200).body("nome", equalTo("Marina Lopes"));
    }

    @Test
    void transicoesInvalidas() {
        assertThrows(RegraNegocioException.class,
                () -> OrcamentoResource.validarTransicao(Orcamento.Status.NOVO, Orcamento.Status.APROVADO));
        assertThrows(RegraNegocioException.class,
                () -> OrcamentoResource.validarTransicao(Orcamento.Status.RECUSADO, Orcamento.Status.NOVO));
    }

    @Test
    void contaPedidosNasMetricas() {
        given().when().get("/q/metrics").then().statusCode(200).body(containsString("pedal_orcamentos_criados_total"));
    }
}
