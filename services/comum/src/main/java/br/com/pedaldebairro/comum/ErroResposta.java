package br.com.pedaldebairro.comum;

import java.time.OffsetDateTime;

/**
 * Corpo padronizado de erro devolvido por todos os serviços.
 *
 * @param status  código HTTP
 * @param erro    categoria curta (ex.: "nao_encontrado")
 * @param mensagem texto para o usuário
 * @param momento quando o erro ocorreu
 */
public record ErroResposta(int status, String erro, String mensagem, OffsetDateTime momento) {

    public static ErroResposta de(int status, String erro, String mensagem) {
        return new ErroResposta(status, erro, mensagem, OffsetDateTime.now());
    }
}
