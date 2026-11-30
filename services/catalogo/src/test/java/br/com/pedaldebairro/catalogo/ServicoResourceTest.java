package br.com.pedaldebairro.catalogo;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import java.util.List;
import org.junit.jupiter.api.Test;

@QuarkusTest
class ServicoResourceTest {

    private static final String BASE = "/api/catalogo/servicos";

    @Test
    void listaOsServicosDoCatalogoInicial() {
        given().when().get(BASE)
                .then().statusCode(200)
                .header("X-Instancia", notNullValue())
                .body("size()", greaterThanOrEqualTo(9));
    }

    @Test
    void filtraPorCategoria() {
        given().queryParam("categoria", "Freios").when().get(BASE)
                .then().statusCode(200)
                .body("categoria", everyItem(equalTo("Freios")))
                .body("size()", equalTo(2));
    }

    @Test
    void filtraPorIds() {
        given().queryParam("ids", "1, 3").when().get(BASE)
                .then().statusCode(200)
                .body("id", hasSize(2));
    }

    @Test
    void idsInvalidosDevolvem400() {
        given().queryParam("ids", "1,abc").when().get(BASE)
                .then().statusCode(400)
                .body("erro", equalTo("requisicao_invalida"));
    }

    @Test
    void buscaPorId() {
        given().when().get(BASE + "/1")
                .then().statusCode(200)
                .body("nome", equalTo("Revisão completa"));
    }

    @Test
    void buscaInexistenteDevolve404Padronizado() {
        given().when().get(BASE + "/9999")
                .then().statusCode(404)
                .body("status", equalTo(404))
                .body("erro", equalTo("nao_encontrado"));
    }

    @Test
    void criaAlteraEDesativaUmServico() {
        String corpo = """
                {"nome":"Lavagem","descricao":"Lavagem completa a seco","categoria":"Estética","preco":30.00,"duracaoMinutos":30}
                """;
        Integer id = given().contentType(ContentType.JSON).body(corpo)
                .when().post(BASE)
                .then().statusCode(201)
                .header("Location", notNullValue())
                .extract().path("id");

        given().contentType(ContentType.JSON).body(corpo.replace("30.00", "35.00"))
                .when().put(BASE + "/" + id)
                .then().statusCode(200).body("preco", equalTo(35.0f));

        given().when().delete(BASE + "/" + id).then().statusCode(204);
        given().queryParam("categoria", "Estética").when().get(BASE).then().body("size()", equalTo(0));
    }

    @Test
    void rejeitaServicoInvalido() {
        given().contentType(ContentType.JSON)
                .body("{\"nome\":\"\",\"descricao\":\"x\",\"categoria\":\"x\",\"preco\":-1,\"duracaoMinutos\":1}")
                .when().post(BASE)
                .then().statusCode(400);
    }

    @Test
    void converteListaDeIds() {
        assertEquals(List.of(1L, 2L), ServicoResource.converterIds(" 1,2 ,"));
        assertThrows(IllegalArgumentException.class, () -> ServicoResource.converterIds("x"));
    }

    @Test
    void expoeSaudeEMetricas() {
        given().when().get("/q/health/ready").then().statusCode(200);
        given().when().get("/q/metrics").then().statusCode(200);
    }
}
