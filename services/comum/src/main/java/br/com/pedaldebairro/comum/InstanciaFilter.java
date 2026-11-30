package br.com.pedaldebairro.comum;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.ext.Provider;

/**
 * Acrescenta o cabeçalho {@code X-Instancia} com o nome do container que atendeu.
 * Serve para demonstrar o balanceamento do proxy quando um serviço é escalado.
 */
@Provider
public class InstanciaFilter implements ContainerResponseFilter {

    static final String CABECALHO = "X-Instancia";
    private static final String INSTANCIA = System.getenv().getOrDefault("HOSTNAME", "local");

    @Override
    public void filter(ContainerRequestContext requisicao, ContainerResponseContext resposta) {
        resposta.getHeaders().putSingle(CABECALHO, INSTANCIA);
    }
}
