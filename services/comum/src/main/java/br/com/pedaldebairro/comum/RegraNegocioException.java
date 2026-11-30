package br.com.pedaldebairro.comum;

/** Operação que viola uma regra do negócio (horário lotado, estoque insuficiente...): vira HTTP 409. */
public class RegraNegocioException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
