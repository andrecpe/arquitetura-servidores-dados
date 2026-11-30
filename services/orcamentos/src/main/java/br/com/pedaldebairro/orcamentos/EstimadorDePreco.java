package br.com.pedaldebairro.orcamentos;

import jakarta.enterprise.context.ApplicationScoped;
import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.eclipse.microprofile.faulttolerance.Fallback;
import org.eclipse.microprofile.faulttolerance.Retry;
import org.eclipse.microprofile.faulttolerance.Timeout;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

/**
 * Estima o valor de um orçamento somando os preços de referência do catálogo.
 * Se o catálogo estiver lento ou fora do ar, o orçamento é aceito mesmo assim, sem estimativa
 * (tolerância a falhas: timeout, uma nova tentativa e fallback).
 */
@ApplicationScoped
public class EstimadorDePreco {

    private static final Logger LOG = Logger.getLogger(EstimadorDePreco.class);

    private final CatalogoClient catalogo;

    public EstimadorDePreco(@RestClient CatalogoClient catalogo) {
        this.catalogo = catalogo;
    }

    @Timeout(value = 2, unit = ChronoUnit.SECONDS)
    @Retry(maxRetries = 1, delay = 200)
    @Fallback(fallbackMethod = "semEstimativa")
    public Optional<BigDecimal> estimar(List<Long> servicosIds) {
        if (servicosIds.isEmpty()) {
            return Optional.empty();
        }
        String ids = servicosIds.stream().map(String::valueOf).collect(Collectors.joining(","));
        return Optional.of(catalogo.porIds(ids).stream()
                .map(CatalogoClient.ServicoCatalogo::preco)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    Optional<BigDecimal> semEstimativa(List<Long> servicosIds) {
        LOG.warn("Catálogo indisponível: orçamento registrado sem estimativa de valor");
        return Optional.empty();
    }
}
