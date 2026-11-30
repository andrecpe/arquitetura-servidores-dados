package br.com.pedaldebairro.agenda;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import java.time.Clock;
import java.time.ZoneId;

/** Relógio da aplicação no fuso da oficina; nos testes pode ser trocado por um relógio fixo. */
public class Relogio {

    public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    @Produces
    @ApplicationScoped
    Clock relogio() {
        return Clock.system(FUSO);
    }
}
