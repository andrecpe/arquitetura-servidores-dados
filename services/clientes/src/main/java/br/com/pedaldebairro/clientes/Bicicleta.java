package br.com.pedaldebairro.clientes;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.List;

/** Bicicleta de um cliente. */
@Entity
@Table(name = "bicicleta")
public class Bicicleta extends PanacheEntityBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "cliente_id", nullable = false)
    public Long clienteId;

    @Column(nullable = false, length = 40)
    public String marca;

    @Column(nullable = false, length = 60)
    public String modelo;

    @Column(nullable = false, length = 20)
    public String tipo;

    public Integer aro;

    @Column(length = 30)
    public String cor;

    public static List<Bicicleta> doCliente(Long clienteId) {
        return list("clienteId = ?1 order by id", clienteId);
    }
}
