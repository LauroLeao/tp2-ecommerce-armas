package com.ecommerce.resource;

import com.ecommerce.dto.ProdutoRequestDTO;
import com.ecommerce.dto.ProdutoResponseDTO;
import com.ecommerce.dto.PageResponse;
import com.ecommerce.service.ProdutoService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.annotation.security.RolesAllowed;

@Path("/produtos")
@RolesAllowed("ADMIN")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ProdutoResource {

    private final ProdutoService service;

    public ProdutoResource(ProdutoService service) {
        this.service = service;
    }

    @GET
    public PageResponse<ProdutoResponseDTO> listar(
            @QueryParam("nome") String nome,
            @QueryParam("page") @DefaultValue("0") int page,
            @QueryParam("pageSize") @DefaultValue("10") int pageSize) {
        if (page < 0 || pageSize < 1 || pageSize > 100) {
            throw new BadRequestException("Page deve ser >= 0 e pageSize deve estar entre 1 e 100");
        }
        return service.listar(nome, page, pageSize);
    }

    @GET
    @Path("/{id}")
    public ProdutoResponseDTO buscarPorId(@PathParam("id") Long id) {
        return service.buscarPorId(id);
    }

    @GET
    @Path("/{id}/imagem")
    @Produces({"image/png", "image/jpeg"})
    public Response buscarImagem(@PathParam("id") Long id) {
        return ArquivoResponse.imagem(service.buscarImagem(id), null);
    }

    @GET
    @Path("/{id}/imagem/download")
    @Produces({"image/png", "image/jpeg"})
    public Response baixarImagem(@PathParam("id") Long id) {
        return ArquivoResponse.imagem(service.buscarImagem(id), "produto-" + id);
    }

    @POST
    public Response cadastrar(@Valid ProdutoRequestDTO produto) {
        return Response.status(Response.Status.CREATED)
                .entity(service.cadastrar(produto))
                .build();
    }

    @PUT
    @Path("/{id}")
    public ProdutoResponseDTO editar(@PathParam("id") Long id, @Valid ProdutoRequestDTO produto) {
        return service.editar(id, produto);
    }

    public record PublicacaoLoja(@NotNull Boolean publicado) {}

    @PUT
    @Path("/{id}/publicacao")
    public ProdutoResponseDTO alterarPublicacao(@PathParam("id") Long id, @NotNull @Valid PublicacaoLoja dados) {
        return service.alterarPublicacaoLoja(id, dados.publicado());
    }

    @DELETE
    @Path("/{id}")
    public Response excluir(@PathParam("id") Long id) {
        service.excluir(id);
        return Response.noContent().build();
    }
}
