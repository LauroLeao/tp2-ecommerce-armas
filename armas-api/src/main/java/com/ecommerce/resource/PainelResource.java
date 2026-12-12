package com.ecommerce.resource;

import com.ecommerce.dto.PedidoResponseDTO;
import com.ecommerce.model.Cliente;
import com.ecommerce.model.Pedido;
import com.ecommerce.model.StatusPedido;
import com.ecommerce.model.Usuario;
import com.ecommerce.repository.ProdutoRepository;
import com.ecommerce.service.PedidoService;
import com.ecommerce.service.identity.ContaService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.List;

@Path("/painel")
@Produces(MediaType.APPLICATION_JSON)
public class PainelResource {
    private final ContaService contas;
    private final PedidoService pedidos;
    private final ProdutoRepository produtos;

    public PainelResource(ContaService contas, PedidoService pedidos, ProdutoRepository produtos) {
        this.contas = contas;
        this.pedidos = pedidos;
        this.produtos = produtos;
    }

    public record ResumoAdmin(long produtos, long semEstoque, long clientes, long pedidosPendentes,
                              long pedidosConfirmados) {}
    public record ResumoCliente(long pedidos, long pendentes, List<PedidoResponseDTO> recentes) {}

    @GET
    @Path("/admin")
    @RolesAllowed("ADMIN")
    public ResumoAdmin admin() {
        return new ResumoAdmin(produtos.contarAtivos(), produtos.contarAtivosSemEstoque(), Cliente.count(),
                Pedido.count("status", StatusPedido.PENDENTE),
                Pedido.count("status", StatusPedido.CONFIRMADO));
    }

    @GET
    @Path("/cliente")
    @RolesAllowed("CLIENTE")
    public ResumoCliente cliente() {
        Usuario usuario = contas.usuarioAtual();
        if (usuario == null || usuario.cliente == null) throw new jakarta.ws.rs.ForbiddenException();
        List<PedidoResponseDTO> todos = pedidos.listar(usuario.cliente.id);
        long pendentes = todos.stream().filter(p -> p.status() == StatusPedido.PENDENTE).count();
        return new ResumoCliente(todos.size(), pendentes, todos.stream().limit(5).toList());
    }
}
