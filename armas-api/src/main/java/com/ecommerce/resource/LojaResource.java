package com.ecommerce.resource;

import com.ecommerce.dto.CategoriaResponseDTO;
import com.ecommerce.dto.LojaCheckoutDTO;
import com.ecommerce.dto.LojaProdutoDTO;
import com.ecommerce.dto.PedidoResponseDTO;
import com.ecommerce.service.CatalogoLoja;
import com.ecommerce.service.CategoriaService;
import com.ecommerce.service.PedidoService;
import com.ecommerce.service.ProdutoService;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;

@Path("/loja")
@Produces(MediaType.APPLICATION_JSON)
public class LojaResource {
    private final CatalogoLoja catalogo;
    private final PedidoService pedidos;
    private final ProdutoService produtos;
    private final CategoriaService categorias;

    public LojaResource(CatalogoLoja catalogo, PedidoService pedidos, ProdutoService produtos,
                        CategoriaService categorias) {
        this.catalogo = catalogo;
        this.pedidos = pedidos;
        this.produtos = produtos;
        this.categorias = categorias;
    }

    @GET
    @Path("/categorias")
    @PermitAll
    public List<String> categorias() {
        return categorias.listar().stream().map(CategoriaResponseDTO::nome).toList();
    }

    @GET
    @Path("/catalogo")
    @PermitAll
    public List<LojaProdutoDTO> catalogo(@QueryParam("q") String busca,
                                         @QueryParam("categoria") String categoria,
                                         @QueryParam("ordem") String ordem) {
        return catalogo.listar(busca, categoria, ordem);
    }

    @GET
    @Path("/catalogo/{codigo}")
    @PermitAll
    public LojaProdutoDTO detalhe(@PathParam("codigo") String codigo) {
        return catalogo.detalhe(codigo);
    }

    @GET
    @Path("/catalogo/{codigo}/imagem")
    @Produces({"image/png", "image/jpeg"})
    @PermitAll
    @Transactional
    public Response imagem(@PathParam("codigo") String codigo) {
        var produto = catalogo.produtoPublicado(codigo);
        return ArquivoResponse.imagem(produtos.buscarImagem(produto.id), null);
    }

    @GET
    @Path("/pedidos")
    @RolesAllowed("CLIENTE")
    public List<PedidoResponseDTO> meusPedidos() {
        return pedidos.listarDoClienteAtual();
    }

    @POST
    @Path("/pedidos")
    @RolesAllowed("CLIENTE")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response finalizar(@NotNull @Valid LojaCheckoutDTO dados) {
        return Response.status(Response.Status.CREATED).entity(pedidos.cadastrarDaLoja(dados)).build();
    }
}