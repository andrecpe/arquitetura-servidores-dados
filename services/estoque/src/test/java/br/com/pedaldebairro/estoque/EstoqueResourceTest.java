package br.com.pedaldebairro.estoque;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

@QuarkusTest
class EstoqueResourceTest {

    private static final String BASE = "/api/estoque";

    @Test
    void listaEBuscaPecas() {
        given().when().get(BASE + "/pecas").then().statusCode(200).body("size()", greaterThanOrEqualTo(8));
        given().queryParam("busca", "câmara").when().get(BASE + "/pecas").then().statusCode(200).body("sku", hasSize(2));
        given().queryParam("busca", "corr-9").when().get(BASE + "/pecas").then().statusCode(200).body("[0].sku", equalTo("CORR-9V"));
    }

    @Test
    void alertasMostramPecasNoMinimo() {
        given().when().get(BASE + "/alertas")
                .then().statusCode(200)
                .body("sku", hasItem("CAM-29"))
                .body("sku", hasItem("OLEO-LUB"))
                .body("sku", not(hasItem("CABO-CAMB")));
    }

    @Test
    void entradaESaidaAtualizamOSaldo() {
        given().contentType(ContentType.JSON).body("{\"tipo\":\"ENTRADA\",\"quantidade\":5,\"motivo\":\"Compra fornecedor\"}")
                .when().post(BASE + "/pecas/7/movimentacoes")
                .then().statusCode(201).body("saldoApos", equalTo(25));
        given().contentType(ContentType.JSON).body("{\"tipo\":\"SAIDA\",\"quantidade\":2,\"motivo\":\"OS PB-0001\"}")
                .when().post(BASE + "/pecas/7/movimentacoes")
                .then().statusCode(201).body("saldoApos", equalTo(23));
        given().when().get(BASE + "/pecas/7").then().body("quantidade", equalTo(23));
        given().when().get(BASE + "/pecas/7/movimentacoes").then().statusCode(200).body("size()", equalTo(2));
    }

    @Test
    void naoDeixaOSaldoFicarNegativo() {
        given().contentType(ContentType.JSON).body("{\"tipo\":\"SAIDA\",\"quantidade\":50,\"motivo\":\"Teste\"}")
                .when().post(BASE + "/pecas/3/movimentacoes")
                .then().statusCode(409).body("mensagem", containsString("insuficiente"));
    }

    @Test
    void cadastraPecaERecusaSkuRepetido() {
        String corpo = "{\"sku\":\"GRIP-ERG\",\"nome\":\"Manopla ergonômica\",\"categoria\":\"Acessórios\","
                + "\"quantidade\":6,\"minimo\":2,\"precoUnitario\":59.90}";
        given().contentType(ContentType.JSON).body(corpo).when().post(BASE + "/pecas").then().statusCode(201);
        given().contentType(ContentType.JSON).body(corpo).when().post(BASE + "/pecas").then().statusCode(409);
    }

    @Test
    void validaEntradas() {
        given().contentType(ContentType.JSON).body("{\"sku\":\"minúsculo\",\"nome\":\"x\",\"categoria\":\"x\",\"precoUnitario\":1}")
                .when().post(BASE + "/pecas").then().statusCode(400);
        given().contentType(ContentType.JSON).body("{\"tipo\":\"SAIDA\",\"quantidade\":0,\"motivo\":\"\"}")
                .when().post(BASE + "/pecas/1/movimentacoes").then().statusCode(400);
        given().when().get(BASE + "/pecas/999").then().statusCode(404);
        given().when().get(BASE + "/pecas/999/movimentacoes").then().statusCode(404);
    }

    @Test
    void publicaIndicadorDeReposicao() {
        given().when().get("/q/metrics").then().statusCode(200).body(containsString("pedal_estoque_pecas_para_repor"));
    }

    @Test
    void regraDeReposicao() {
        Peca peca = new Peca();
        peca.quantidade = 2;
        peca.minimo = 2;
        assertTrue(peca.precisaRepor());
        peca.quantidade = 3;
        assertFalse(peca.precisaRepor());
    }
}
