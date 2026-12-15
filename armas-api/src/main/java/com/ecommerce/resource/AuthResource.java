package com.ecommerce.resource;

import com.ecommerce.dto.CadastroContaDTO;
import com.ecommerce.dto.ClienteRequestDTO;
import com.ecommerce.dto.ClienteResponseDTO;
import com.ecommerce.dto.LoginRequestDTO;
import com.ecommerce.dto.RecuperacaoSenhaDTO;
import com.ecommerce.dto.SessaoDTO;
import com.ecommerce.exception.CadastroException;
import com.ecommerce.model.Cliente;
import com.ecommerce.model.Usuario;
import com.ecommerce.security.CookieOidcAuthenticationMechanism;
import com.ecommerce.service.ClienteService;
import com.ecommerce.service.identity.ContaService;
import com.ecommerce.service.identity.IdentityProvider;
import com.ecommerce.service.identity.RecuperacaoSenhaService;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.Locale;
import java.util.Map;

@Path("/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuthResource {
    @Inject ClienteService clientes;
    @Inject ContaService contas;
    @Inject IdentityProvider provedor;
    @Inject RecuperacaoSenhaService recuperacao;
    @ConfigProperty(name = "arsenal.auth.cookie-secure") boolean cookieSeguro;

    @POST
    @Path("/cadastro")
    @PermitAll
    @Transactional
    public Response cadastrar(@Valid CadastroContaDTO dados) {
        if (dados.cliente() == null) throw new BadRequestException("Informe os dados do cliente.");
        String email = normalizar(dados.cliente().email());
        if (Usuario.count("email", email) > 0) throw new CadastroException("Este e-mail ja possui uma conta.", 409);
        ClienteResponseDTO criado = clientes.cadastrar(dados.cliente());
        Usuario usuario = new Usuario();
        usuario.email = email;
        usuario.perfil = "CLIENTE";
        usuario.cliente = Cliente.findById(criado.id());
        usuario.keycloakId = contas.criarNoProvedor(email, dados.senha(), criado.nome(), "CLIENTE");
        usuario.persist();
        usuario.flush();
        return Response.status(Response.Status.CREATED).entity(criado).build();
    }

    @POST
    @Path("/login")
    @PermitAll
    public Response login(@Valid LoginRequestDTO dados) {
        return cookies(provedor.entrar(normalizar(dados.email()), dados.senha()));
    }

    @POST
    @Path("/recuperar-senha")
    @PermitAll
    public Response recuperarSenha(@NotNull @Valid RecuperacaoSenhaDTO dados) {
        recuperacao.solicitar(normalizar(dados.email()));
        return Response.accepted().header("Cache-Control", "no-store").build();
    }

    @POST
    @Path("/refresh")
    @PermitAll
    public Response renovar(@CookieParam(CookieOidcAuthenticationMechanism.REFRESH_COOKIE) String refresh) {
        if (refresh == null || refresh.isBlank()) return limpar(Response.status(401)).build();
        try {
            return cookies(provedor.renovar(refresh));
        } catch (CadastroException e) {
            if (e.status() == 401) return limpar(Response.status(401)).build();
            throw e;
        }
    }

    @GET
    @Path("/me")
    @RolesAllowed({"ADMIN", "CLIENTE"})
    public Response me() {
        Usuario usuario = contas.usuarioAtual();
        Cliente cliente = usuario.cliente;
        SessaoDTO dados = new SessaoDTO(usuario.email, usuario.perfil, cliente == null ? null : cliente.id,
                cliente == null ? "Administrador" : cliente.nome);
        return Response.ok(dados).header("Cache-Control", "no-store").build();
    }

    @GET
    @Path("/me/cliente")
    @RolesAllowed("CLIENTE")
    public ClienteResponseDTO meuCadastro() {
        return clientes.buscarPorId(clienteAtual().id);
    }

    @PUT
    @Path("/me/cliente")
    @RolesAllowed("CLIENTE")
    @Transactional
    public ClienteResponseDTO atualizarMeuCadastro(@Valid ClienteRequestDTO dados) {
        Usuario usuario = contas.usuarioAtual();
        if (!usuario.email.equalsIgnoreCase(dados.email().trim())) {
            throw new BadRequestException("O e-mail da conta deve ser alterado pelo administrador.");
        }
        return clientes.editar(clienteAtual().id, dados);
    }

    @GET
    @Path("/me/foto")
    @RolesAllowed("CLIENTE")
    @Produces({"image/png", "image/jpeg"})
    public Response minhaFoto() {
        return ArquivoResponse.imagem(clientes.buscarFoto(clienteAtual().id), null);
    }

    @GET
    @Path("/me/foto/download")
    @RolesAllowed("CLIENTE")
    @Produces({"image/png", "image/jpeg"})
    public Response baixarMinhaFoto() {
        return ArquivoResponse.imagem(clientes.buscarFoto(clienteAtual().id), "minha-foto");
    }

    @POST
    @Path("/logout")
    @PermitAll
    public Response sair(@CookieParam(CookieOidcAuthenticationMechanism.REFRESH_COOKIE) String refresh) {
        try {
            provedor.sair(refresh);
            return limpar(Response.noContent()).build();
        } catch (CadastroException e) {
            return limpar(Response.status(e.status()).entity(Map.of("mensagem", e.getMessage()))).build();
        }
    }

    private Cliente clienteAtual() {
        Cliente cliente = contas.usuarioAtual().cliente;
        if (cliente == null) throw new ForbiddenException("Conta sem cadastro de cliente.");
        return cliente;
    }

    private Response cookies(IdentityProvider.Tokens tokens) {
        return Response.noContent().header("Cache-Control", "no-store")
                .header("Set-Cookie", cookie(CookieOidcAuthenticationMechanism.ACCESS_COOKIE, tokens.accessToken(), tokens.expiresIn()))
                .header("Set-Cookie", cookie(CookieOidcAuthenticationMechanism.REFRESH_COOKIE, tokens.refreshToken(), tokens.refreshExpiresIn()))
                .build();
    }

    private Response.ResponseBuilder limpar(Response.ResponseBuilder resposta) {
        return resposta.header("Cache-Control", "no-store")
                .header("Set-Cookie", cookie(CookieOidcAuthenticationMechanism.ACCESS_COOKIE, "", 0))
                .header("Set-Cookie", cookie(CookieOidcAuthenticationMechanism.REFRESH_COOKIE, "", 0));
    }

    private String cookie(String nome, String valor, long maxAge) {
        return nome + "=" + valor + "; Path=/; Max-Age=" + Math.max(0, maxAge)
                + "; HttpOnly; SameSite=Strict" + (cookieSeguro ? "; Secure" : "");
    }

    private String normalizar(String valor) {
        return valor.trim().toLowerCase(Locale.ROOT);
    }
}
