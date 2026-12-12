package com.ecommerce.service;

import com.ecommerce.dto.PedidoRequestDTO;
import com.ecommerce.dto.LojaCheckoutDTO;
import com.ecommerce.service.identity.ContaService;
import jakarta.ws.rs.ForbiddenException;
import com.ecommerce.dto.PedidoResponseDTO;
import com.ecommerce.exception.CadastroException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.model.Cliente;
import com.ecommerce.model.ItemPedido;
import com.ecommerce.model.Pedido;
import com.ecommerce.model.Produto;
import com.ecommerce.model.StatusPedido;
import com.ecommerce.repository.PedidoRepository;
import com.ecommerce.repository.ProdutoRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;

@ApplicationScoped
public class PedidoService {
    private final PedidoRepository pedidos;
    private final ContaService contas;
    private final CatalogoLoja catalogo;
    private final ProdutoRepository produtos;
    private final ClienteEnderecoService enderecos;

    @Inject
    EntityManager entityManager;

    public PedidoService(PedidoRepository pedidos, ContaService contas, CatalogoLoja catalogo,
                         ProdutoRepository produtos, ClienteEnderecoService enderecos) {
        this.pedidos = pedidos;
        this.contas = contas;
        this.catalogo = catalogo;
        this.produtos = produtos;
        this.enderecos = enderecos;
    }

    @Transactional
    public List<PedidoResponseDTO> listar(Long clienteId) {
        return pedidos.listar(clienteId).stream().map(PedidoResponseDTO::from).toList();
    }

    @Transactional
    public PedidoResponseDTO buscar(Long id) {
        return PedidoResponseDTO.from(encontrar(id));
    }

    @Transactional
    public PedidoResponseDTO cadastrar(PedidoRequestDTO dados) {
        Cliente cliente = Cliente.findById(dados.clienteId());
        if (cliente == null) throw new ResourceNotFoundException("Cliente nao encontrado");
        Pedido pedido = novoPedido(cliente);
        var produtosUsados = new HashSet<Long>();
        for (var itemDados : dados.itens()) {
            if (!produtosUsados.add(itemDados.produtoId())) {
                throw new CadastroException("Inclua cada produto uma vez e ajuste sua quantidade.", 400);
            }
            Produto produto = produtos.bloquearAtivo(itemDados.produtoId())
                    .orElseThrow(() -> new ResourceNotFoundException("Produto nao encontrado"));
            adicionarItem(pedido, produto, produto.nome, itemDados.quantidade());
        }
        return salvar(pedido);
    }

    @Transactional
    public List<PedidoResponseDTO> listarDoClienteAtual() {
        return listar(clienteAtual().id);
    }

    @Transactional
    public PedidoResponseDTO cadastrarDaLoja(LojaCheckoutDTO dados) {
        Cliente cliente = entityManager.find(Cliente.class, clienteAtual().id, LockModeType.PESSIMISTIC_WRITE);
        var jaCriado = pedidos.buscarCheckout(cliente.id, dados.referencia());
        if (jaCriado.isPresent()) return PedidoResponseDTO.from(jaCriado.get());

        Pedido pedido = novoPedido(cliente);
        pedido.checkoutReferencia = dados.referencia();
        pedido.entregaLoja = dados.entrega().name();
        if (dados.entrega() == LojaCheckoutDTO.Entrega.PADRAO) {
            if (dados.enderecoId() != null) {
                pedido.enderecoEntrega = enderecos.paraEntrega(dados.enderecoId(), cliente.id);
            } else if (dados.endereco() != null) {
                pedido.enderecoEntrega = dados.endereco().formatado();
            } else {
                throw new CadastroException("Informe o endereço de entrega.", 400);
            }
        }
        pedido.frete = BigDecimal.valueOf(dados.entrega().centavos(), 2);
        pedido.total = pedido.frete;
        var codigos = new HashSet<String>();
        for (var item : dados.itens()) {
            if (!codigos.add(item.codigo())) {
                throw new CadastroException("Inclua cada produto uma vez e ajuste sua quantidade.", 400);
            }
            Produto produto = catalogo.bloquearPublicado(item.codigo());
            adicionarItem(pedido, produto, catalogo.nomeSeguro(produto), item.quantidade());
        }
        if (pedido.total.compareTo(BigDecimal.valueOf(dados.totalCentavos(), 2)) != 0) {
            throw new CadastroException("O preço mudou. Revise o carrinho antes de confirmar.", 409);
        }
        return salvar(pedido);
    }

    private Cliente clienteAtual() {
        Cliente cliente = contas.usuarioAtual().cliente;
        if (cliente == null) throw new ForbiddenException("Conta sem cadastro de cliente.");
        return cliente;
    }

    private Pedido novoPedido(Cliente cliente) {
        Pedido pedido = new Pedido();
        pedido.cliente = cliente;
        pedido.criadoEm = Instant.now();
        return pedido;
    }

    private void adicionarItem(Pedido pedido, Produto produto, String nome, int quantidade) {
        if (produto.estoque < quantidade) {
            throw new CadastroException("Estoque insuficiente para " + nome + ".", 409);
        }
        ItemPedido item = new ItemPedido();
        item.pedido = pedido;
        item.produto = produto;
        item.nomeProduto = nome;
        item.quantidade = quantidade;
        item.precoUnitario = BigDecimal.valueOf(produto.preco).setScale(2, RoundingMode.HALF_UP);
        pedido.itens.add(item);
        pedido.total = pedido.total.add(item.precoUnitario.multiply(BigDecimal.valueOf(item.quantidade)));
    }

    private PedidoResponseDTO salvar(Pedido pedido) {
        pedidos.persist(pedido);
        pedidos.flush();
        return PedidoResponseDTO.from(pedido);
    }

    @Transactional
    public PedidoResponseDTO alterarStatus(Long id, StatusPedido novoStatus) {
        Pedido pedido = entityManager.find(Pedido.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (pedido == null) throw new ResourceNotFoundException("Pedido nao encontrado");
        if (novoStatus == StatusPedido.PENDENTE || pedido.status == StatusPedido.CANCELADO) {
            throw new CadastroException("Este pedido nao pode voltar ao estado pendente ou sair do cancelamento.", 409);
        }
        if (pedido.status == novoStatus) return PedidoResponseDTO.from(pedido);
        if (novoStatus == StatusPedido.CONFIRMADO) {
            for (ItemPedido item : pedido.itens) {
                Produto produto = produtos.bloquearAtivo(item.produto.id)
                        .orElseThrow(() -> new CadastroException("O produto " + item.nomeProduto + " saiu do estoque.", 409));
                if (produto.estoque < item.quantidade) {
                    throw new CadastroException("Estoque insuficiente para " + item.nomeProduto + ".", 409);
                }
                produto.estoque -= item.quantidade;
            }
        } else if (pedido.status == StatusPedido.CONFIRMADO && novoStatus == StatusPedido.CANCELADO) {
            for (ItemPedido item : pedido.itens) {
                produtos.bloquearAtivo(item.produto.id).ifPresent(produto -> produto.estoque += item.quantidade);
            }
        }
        pedido.status = novoStatus;
        pedidos.flush();
        return PedidoResponseDTO.from(pedido);
    }

    private Pedido encontrar(Long id) {
        return pedidos.findByIdOptional(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido nao encontrado"));
    }
}
