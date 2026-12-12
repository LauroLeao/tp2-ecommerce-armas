package com.ecommerce.repository;

import com.ecommerce.model.ClienteEndereco;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class ClienteEnderecoRepository implements PanacheRepository<ClienteEndereco> {
    public List<ClienteEndereco> listar(Long clienteId) {
        return list("cliente.id = ?1 order by principal desc, id", clienteId);
    }

    public Optional<ClienteEndereco> principal(Long clienteId) {
        return find("cliente.id = ?1 and principal = true", clienteId).firstResultOptional();
    }

    public Optional<ClienteEndereco> buscarDoCliente(Long id, Long clienteId) {
        return find("id = ?1 and cliente.id = ?2", id, clienteId).firstResultOptional();
    }
}
