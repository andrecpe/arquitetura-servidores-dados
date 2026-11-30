package br.com.pedaldebairro.ordens;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

@QuarkusTest
class OrdemResourceTest {

    private static final String BASE = "/api/ordens";

    @Test
    void abreOrdemComCodigoEHistorico() {
        String corpo = """
                {"clienteNome":"Gil","clienteTelefone":"(11) 95555-0777","bicicleta":"Sense","problema":"Raio quebrado"}
                """;
        String codigo = given().contentType(ContentType.JSON)
                .body(corpo)
                .when().post(BASE)
                .then().statusCode(201)
                .body("codigo", matchesPattern("PB-\\d{4}"))
                .body("status", equalTo("RECEBIDA"))
                .body("$", not(hasKey("clienteTelefone")))
                .extract().path("codigo");

        given().queryParam("final", "0777").when().get(BASE + "/acompanhar/" + codigo.toLowerCase())
                .then().statusCode(200)
                .body("historico", hasSize(1))
                .body("historico[0].status", equalTo("RECEBIDA"));
    }

    @Test
    void avancaEtapasValidasERecusaSaltos() {
        Integer id = given().contentType(ContentType.JSON)
                .body("{\"clienteNome\":\"Hugo\",\"clienteTelefone\":\"11955550888\",\"bicicleta\":\"Caloi\",\"problema\":\"Freio\"}")
                .when().post(BASE).then().statusCode(201).extract().path("id");

        given().contentType(ContentType.JSON).body("{\"status\":\"PRONTA\"}")
                .when().patch(BASE + "/" + id + "/status")
                .then().statusCode(409).body("mensagem", containsString("EM_DIAGNOSTICO"));

        for (String etapa : new String[] {"EM_DIAGNOSTICO", "EM_REPARO", "PRONTA", "ENTREGUE"}) {
            given().contentType(ContentType.JSON).body("{\"status\":\"" + etapa + "\",\"observacao\":\"ok\"}")
                    .when().patch(BASE + "/" + id + "/status")
                    .then().statusCode(200).body("status", equalTo(etapa));
        }
        given().when().get("/q/metrics").then().body(containsString("pedal_ordens_etapas_total"));
    }

    @Test
    void acompanhamentoExigeFinalDoTelefoneCorreto() {
        given().queryParam("final", "0101").when().get(BASE + "/acompanhar/PB-0001")
                .then().statusCode(200)
                .body("status", equalTo("EM_REPARO"))
                .body("historico", hasSize(3))
                .body("$", not(hasKey("clienteNome")));
        given().queryParam("final", "9999").when().get(BASE + "/acompanhar/PB-0001").then().statusCode(404);
        given().when().get(BASE + "/acompanhar/PB-0001").then().statusCode(404);
        given().queryParam("final", "0101").when().get(BASE + "/acompanhar/PB-9999").then().statusCode(404);
    }

    @Test
    void listaPorStatusEBuscaPorId() {
        given().queryParam("status", "AGUARDANDO_PECA").when().get(BASE)
                .then().statusCode(200).body("status", everyItem(equalTo("AGUARDANDO_PECA")));
        given().when().get(BASE).then().statusCode(200);
        given().when().get(BASE + "/3").then().statusCode(200).body("codigo", equalTo("PB-0003"));
        given().when().get(BASE + "/999").then().statusCode(404);
    }

    @Test
    void atualizaPrevisaoAoAvancar() {
        given().contentType(ContentType.JSON).body("{\"status\":\"EM_REPARO\",\"previsao\":\"2099-01-10\"}")
                .when().patch(BASE + "/2/status")
                .then().statusCode(200).body("previsao", equalTo("2099-01-10"));
    }

    @Test
    void validaAbertura() {
        given().contentType(ContentType.JSON).body("{\"clienteNome\":\"\",\"previsao\":\"2000-01-01\"}")
                .when().post(BASE).then().statusCode(400);
    }

    @Test
    void regrasDeTransicao() {
        assertTrue(StatusOrdem.EM_REPARO.podeIrPara(StatusOrdem.AGUARDANDO_PECA));
        assertFalse(StatusOrdem.ENTREGUE.podeIrPara(StatusOrdem.RECEBIDA));
        assertTrue(StatusOrdem.ENTREGUE.proximos().isEmpty());
    }
}
