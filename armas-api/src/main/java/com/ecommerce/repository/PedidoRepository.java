package com.ecommerce.repository;

import com.ecommerce.model.ItemPedido;
import com.ecommerce.model.Pedido;
import com.ecommerce.model.StatusPedido;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class PedidoRepository implements PanacheRepository<Pedido> {
    public Optional<Pedido> buscarCheckout(Long clienteId, UUID referencia) {
        return find("cliente.id = ?1 and checkoutReferencia = ?2", clienteId, referencia).firstResultOptional();
    }

    public boolean temProdutoEmPedidoPendente(Long produtoId) {
        return ItemPedido.count("produto.id = ?1 and pedido.status = ?2", produtoId, StatusPedido.PENDENTE) > 0;
    }

    public boolean temProdutoNoHistorico(Long produtoId) {
        return ItemPedido.count("produto.id", produtoId) > 0;
    }

    public List<Pedido> listar(Long clienteId) {
        return clienteId == null
                ? find("order by id desc").list()
                : find("cliente.id = ?1 order by id desc", clienteId).list();
    }
}
