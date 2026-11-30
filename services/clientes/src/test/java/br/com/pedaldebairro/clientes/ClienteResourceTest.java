package br.com.pedaldebairro.clientes;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

@QuarkusTest
class ClienteResourceTest {

    private static final String BASE = "/api/clientes";

    @Test
    void listaEBuscaClientes() {
        given().when().get(BASE).then().statusCode(200).body("size()", greaterThanOrEqualTo(3));
        given().queryParam("busca", "marina").when().get(BASE)
                .then().statusCode(200).body("nome", hasSize(1)).body("[0].nome", equalTo("Marina Lopes"));
        given().queryParam("busca", "550102").when().get(BASE)
                .then().statusCode(200).body("[0].nome", equalTo("Carlos Henrique"));
    }

    @Test
    void detalhaClienteComBicicletas() {
        given().when().get(BASE + "/1")
                .then().statusCode(200)
                .body("cliente.nome", equalTo("Marina Lopes"))
                .body("bicicletas", hasSize(2));
    }

    @Test
    void cadastraClienteENormalizaTelefone() {
        given().contentType(ContentType.JSON)
                .body("{\"nome\":\" Joana Prado \",\"telefone\":\"(11) 95555-0199\",\"email\":\"joana@exemplo.test\"}")
                .when().post(BASE)
                .then().statusCode(201)
                .body("nome", equalTo("Joana Prado"))
                .body("telefone", equalTo("11955550199"));
    }

    @Test
    void recusaTelefoneDuplicado() {
        given().contentType(ContentType.JSON)
                .body("{\"nome\":\"Outra Marina\",\"telefone\":\"11955550101\"}")
                .when().post(BASE)
                .then().statusCode(409).body("erro", equalTo("regra_de_negocio"));
    }

    @Test
    void validaDadosDoCliente() {
        given().contentType(ContentType.JSON)
                .body("{\"nome\":\"\",\"telefone\":\"abc\",\"email\":\"nao-e-email\"}")
                .when().post(BASE)
                .then().statusCode(400);
    }

    @Test
    void cadastraEListaBicicletas() {
        given().contentType(ContentType.JSON)
                .body("{\"marca\":\"Caloi\",\"modelo\":\"City Tour\",\"tipo\":\"urbana\",\"aro\":26,\"cor\":\"Vermelha\"}")
                .when().post(BASE + "/3/bicicletas")
                .then().statusCode(201).body("clienteId", equalTo(3));
        given().when().get(BASE + "/3/bicicletas").then().statusCode(200).body("size()", equalTo(2));
    }

    @Test
    void recusaTipoDeBicicletaInvalido() {
        given().contentType(ContentType.JSON)
                .body("{\"marca\":\"X\",\"modelo\":\"Y\",\"tipo\":\"triciclo\",\"aro\":26}")
                .when().post(BASE + "/2/bicicletas")
                .then().statusCode(400);
    }

    @Test
    void clienteInexistenteDevolve404() {
        given().when().get(BASE + "/999").then().statusCode(404);
        given().when().get(BASE + "/999/bicicletas").then().statusCode(404);
    }
}
