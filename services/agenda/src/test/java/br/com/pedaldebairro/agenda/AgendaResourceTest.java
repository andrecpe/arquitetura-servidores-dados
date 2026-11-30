package br.com.pedaldebairro.agenda;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import org.junit.jupiter.api.Test;

@QuarkusTest
class AgendaResourceTest {

    private static final LocalDate HOJE = LocalDate.now(Relogio.FUSO);
    private static final LocalDate SEGUNDA = HOJE.with(TemporalAdjusters.next(DayOfWeek.MONDAY));
    private static final LocalDate TERCA = SEGUNDA.plusDays(1);
    private static final LocalDate SABADO = HOJE.with(TemporalAdjusters.next(DayOfWeek.SATURDAY));
    private static final LocalDate DOMINGO = HOJE.with(TemporalAdjusters.next(DayOfWeek.SUNDAY));

    private static String pedido(LocalDate data, String hora, String nome) {
        return """
                {"data":"%s","hora":"%s","nome":"%s","telefone":"(11) 95555-0123","servico":"Revisão completa"}
                """.formatted(data, hora, nome);
    }

    @Test
    void diaUtilTemDezHorariosComDuasVagas() {
        given().queryParam("data", SEGUNDA.toString()).when().get("/api/agenda/disponibilidade")
                .then().statusCode(200)
                .body("aberto", equalTo(true))
                .body("horarios", hasSize(10))
                .body("horarios[0].hora", equalTo("08:00:00"))
                .body("horarios[0].vagas", equalTo(2));
    }

    @Test
    void sabadoTemCincoHorariosEDomingoFecha() {
        given().queryParam("data", SABADO.toString()).when().get("/api/agenda/disponibilidade")
                .then().statusCode(200).body("horarios", hasSize(5));
        given().queryParam("data", DOMINGO.toString()).when().get("/api/agenda/disponibilidade")
                .then().statusCode(200).body("aberto", equalTo(false)).body("horarios", hasSize(0));
    }

    @Test
    void reservaAteLotarOHorario() {
        given().contentType(ContentType.JSON).body(pedido(TERCA, "10:00", "Ana"))
                .when().post("/api/agenda/agendamentos").then().statusCode(201).body("telefone", equalTo("11955550123"));
        given().contentType(ContentType.JSON).body(pedido(TERCA, "10:00", "Bruno"))
                .when().post("/api/agenda/agendamentos").then().statusCode(201);
        given().contentType(ContentType.JSON).body(pedido(TERCA, "10:00", "Caio"))
                .when().post("/api/agenda/agendamentos").then().statusCode(409).body("mensagem", containsString("lotado"));

        given().queryParam("data", TERCA.toString()).when().get("/api/agenda/disponibilidade")
                .then().body("horarios.find { it.hora == '10:00:00' }.vagas", equalTo(0));
        given().queryParam("data", TERCA.toString()).when().get("/api/agenda/agendamentos")
                .then().statusCode(200).body("size()", equalTo(2));
        given().when().get("/q/metrics").then().body(containsString("pedal_agendamentos_criados_total"));
    }

    @Test
    void cancelaReserva() {
        Integer id = given().contentType(ContentType.JSON).body(pedido(SEGUNDA, "15:00", "Duda"))
                .when().post("/api/agenda/agendamentos").then().statusCode(201).extract().path("id");
        given().when().delete("/api/agenda/agendamentos/" + id).then().statusCode(204);
        given().when().delete("/api/agenda/agendamentos/" + id).then().statusCode(404);
    }

    @Test
    void recusaHorarioForaDoExpediente() {
        given().contentType(ContentType.JSON).body(pedido(SEGUNDA, "19:00", "Eva"))
                .when().post("/api/agenda/agendamentos").then().statusCode(400);
        given().contentType(ContentType.JSON).body(pedido(DOMINGO, "10:00", "Eva"))
                .when().post("/api/agenda/agendamentos").then().statusCode(400);
    }

    @Test
    void recusaPassadoEDataMuitoDistante() {
        LocalDate passado = HOJE.minusWeeks(1).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        given().contentType(ContentType.JSON).body(pedido(passado, "10:00", "Fábio"))
                .when().post("/api/agenda/agendamentos").then().statusCode(409);
        LocalDate longe = SEGUNDA.plusWeeks(10);
        given().contentType(ContentType.JSON).body(pedido(longe, "10:00", "Fábio"))
                .when().post("/api/agenda/agendamentos").then().statusCode(409);
    }

    @Test
    void validaDataInformada() {
        given().when().get("/api/agenda/disponibilidade").then().statusCode(400);
        given().queryParam("data", "31/12/2026").when().get("/api/agenda/disponibilidade").then().statusCode(400);
        given().contentType(ContentType.JSON).body("{\"nome\":\"\"}")
                .when().post("/api/agenda/agendamentos").then().statusCode(400);
    }
}
