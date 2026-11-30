package br.com.pedaldebairro.comum;

import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.config.MeterFilter;
import io.micrometer.core.instrument.distribution.DistributionStatisticConfig;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;
import java.time.Duration;

/**
 * Ajustes das métricas expostas em /q/metrics por todos os serviços:
 * histograma das requisições HTTP (para calcular p95/p99 no Prometheus) e o rótulo
 * "aplicacao" com o nome do serviço.
 */
public class ConfiguracaoMetricas {

    @Produces
    @Singleton
    MeterFilter histogramaHttp() {
        return new MeterFilter() {
            @Override
            public DistributionStatisticConfig configure(Meter.Id id, DistributionStatisticConfig config) {
                if (id.getName().startsWith("http.server.requests")) {
                    return DistributionStatisticConfig.builder()
                            .percentilesHistogram(true)
                            .minimumExpectedValue((double) Duration.ofMillis(1).toNanos())
                            .maximumExpectedValue((double) Duration.ofSeconds(5).toNanos())
                            .build()
                            .merge(config);
                }
                return config;
            }
        };
    }
}
