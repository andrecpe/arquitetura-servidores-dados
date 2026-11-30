package br.com.pedaldebairro.ordens;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/** Ordem de serviço: uma bicicleta deixada na oficina para reparo. */
@Entity
@Table(name = "ordem_servico")
public class OrdemServico extends PanacheEntityBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    /** Código entregue ao cliente para acompanhar o reparo (ex.: PB-0007). */
    @Column(unique = true, length = 12)
    public String codigo;

    @Column(name = "cliente_nome", nullable = false, length = 100)
    public String clienteNome;

    @JsonIgnore
    @Column(name = "cliente_telefone", nullable = false, length = 20)
    public String clienteTelefone;

    @Column(nullable = false, length = 100)
    public String bicicleta;

    @Column(nullable = false, length = 1000)
    public String problema;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    public StatusOrdem status = StatusOrdem.RECEBIDA;

    public LocalDate previsao;

    @Column(name = "criada_em", nullable = false)
    public OffsetDateTime criadaEm = OffsetDateTime.now();

    @Column(name = "atualizada_em", nullable = false)
    public OffsetDateTime atualizadaEm = OffsetDateTime.now();

    public static Optional<OrdemServico> porCodigo(String codigo) {
        return find("codigo", codigo.toUpperCase()).firstResultOptional();
    }

    public static List<OrdemServico> porStatus(StatusOrdem status) {
        if (status == null) {
            return list("order by atualizadaEm desc");
        }
        return list("status = ?1 order by atualizadaEm desc", status);
    }

    /** Confere os 4 últimos dígitos do telefone, para o código sozinho não revelar a ordem. */
    public boolean pertenceAoTelefoneComFinal(String final4) {
        return final4 != null && final4.length() == 4 && clienteTelefone.endsWith(final4);
    }
}
