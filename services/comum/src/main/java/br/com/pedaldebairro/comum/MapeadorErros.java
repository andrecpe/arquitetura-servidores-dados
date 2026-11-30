package br.com.pedaldebairro.comum;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

/** Converte as exceções de domínio em respostas HTTP com corpo {@link ErroResposta}. */
public class MapeadorErros {

    @ServerExceptionMapper
    public Response naoEncontrado(NaoEncontradoException e) {
        return resposta(Response.Status.NOT_FOUND, "nao_encontrado", e.getMessage());
    }

    @ServerExceptionMapper
    public Response regraNegocio(RegraNegocioException e) {
        return resposta(Response.Status.CONFLICT, "regra_de_negocio", e.getMessage());
    }

    @ServerExceptionMapper
    public Response argumentoInvalido(IllegalArgumentException e) {
        return resposta(Response.Status.BAD_REQUEST, "requisicao_invalida", e.getMessage());
    }

    private static Response resposta(Response.Status status, String erro, String mensagem) {
        return Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(ErroResposta.de(status.getStatusCode(), erro, mensagem))
                .build();
    }
}
