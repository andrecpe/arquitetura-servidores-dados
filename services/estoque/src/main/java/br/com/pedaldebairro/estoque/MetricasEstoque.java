package br.com.pedaldebairro.estoque;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.runtime.Startup;
import jakarta.enterprise.context.ApplicationScoped;

/** Indicador para o Grafana: quantas peças estão no mínimo ou abaixo dele. */
@Startup
@ApplicationScoped
public class MetricasEstoque {

    public MetricasEstoque(MeterRegistry metricas) {
        Gauge.builder("pedal_estoque_pecas_para_repor", MetricasEstoque::contarParaRepor)
                .description("Peças com quantidade no mínimo ou abaixo dele")
                .register(metricas);
    }

    static double contarParaRepor() {
        return QuarkusTransaction.requiringNew().call(() -> Peca.count("quantidade <= minimo"));
    }
}
