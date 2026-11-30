package br.com.pedaldebairro.ordens;

import java.util.EnumSet;
import java.util.Set;

/** Etapas do reparo e quais etapas podem vir em seguida. */
public enum StatusOrdem {
    RECEBIDA,
    EM_DIAGNOSTICO,
    AGUARDANDO_PECA,
    EM_REPARO,
    PRONTA,
    ENTREGUE;

    public Set<StatusOrdem> proximos() {
        return switch (this) {
            case RECEBIDA -> EnumSet.of(EM_DIAGNOSTICO);
            case EM_DIAGNOSTICO -> EnumSet.of(AGUARDANDO_PECA, EM_REPARO);
            case AGUARDANDO_PECA -> EnumSet.of(EM_REPARO);
            case EM_REPARO -> EnumSet.of(AGUARDANDO_PECA, PRONTA);
            case PRONTA -> EnumSet.of(ENTREGUE);
            case ENTREGUE -> EnumSet.noneOf(StatusOrdem.class);
        };
    }

    public boolean podeIrPara(StatusOrdem novo) {
        return proximos().contains(novo);
    }
}
