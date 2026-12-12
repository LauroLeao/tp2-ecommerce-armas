package com.ecommerce.resource;

import com.ecommerce.dto.ClienteEnderecoDTO.Dados;
import com.ecommerce.dto.ClienteEnderecoDTO.Resposta;
import com.ecommerce.service.ClienteEnderecoService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;

@Path("/auth/me/enderecos")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed("CLIENTE")
public class ClienteEnderecoResource {
    @Inject ClienteEnderecoService enderecos;

    @GET
    public List<Resposta> listar() {
        return enderecos.listar();
    }

    @POST
    public Response cadastrar(@NotNull @Valid Dados dados) {
        return Response.status(Response.Status.CREATED).entity(enderecos.cadastrar(dados)).build();
    }

    @PUT
    @Path("/{id}")
    public Resposta editar(@PathParam("id") Long id, @NotNull @Valid Dados dados) {
        return enderecos.editar(id, dados);
    }

    @PUT
    @Path("/{id}/principal")
    public Resposta tornarPrincipal(@PathParam("id") Long id) {
        return enderecos.tornarPrincipal(id);
    }
}
