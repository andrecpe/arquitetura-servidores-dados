package br.com.pedaldebairro.clientes;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/** Cliente da oficina. O telefone identifica o cliente no balcão. */
@Entity
@Table(name = "cliente")
public class Cliente extends PanacheEntityBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, length = 100)
    public String nome;

    @Column(nullable = false, unique = true, length = 20)
    public String telefone;

    @Column(length = 120)
    public String email;

    @Column(name = "criado_em", nullable = false)
    public OffsetDateTime criadoEm = OffsetDateTime.now();

    public static Optional<Cliente> porTelefone(String telefone) {
        return find("telefone", telefone).firstResultOptional();
    }

    public static List<Cliente> buscar(String termo) {
        if (termo == null || termo.isBlank()) {
            return list("order by nome");
        }
        String like = "%" + termo.toLowerCase() + "%";
        return list("lower(nome) like ?1 or telefone like ?1 order by nome", like);
    }
}
