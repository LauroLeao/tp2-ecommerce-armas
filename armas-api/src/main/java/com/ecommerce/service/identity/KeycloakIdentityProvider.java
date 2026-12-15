package com.ecommerce.service.identity;

import com.ecommerce.exception.CadastroException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.quarkus.arc.profile.UnlessBuildProfile;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@ApplicationScoped
@UnlessBuildProfile("test")
public class KeycloakIdentityProvider implements IdentityProvider {
    @ConfigProperty(name = "arsenal.keycloak.url") String url;
    @ConfigProperty(name = "arsenal.keycloak.realm") String realm;
    @ConfigProperty(name = "arsenal.keycloak.client-secret") String clientSecret;
    @ConfigProperty(name = "arsenal.keycloak.provision-secret") String provisionSecret;
    @ConfigProperty(name = "arsenal.keycloak.recovery-login-url") String recoveryLoginUrl;
    @Inject ObjectMapper json;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    @Override
    public Tokens entrar(String email, String senha) {
        var form = cliente();
        form.put("grant_type", "password");
        form.put("username", email);
        form.put("password", senha);
        return tokens(postForm(oidc("/token"), form));
    }

    @Override
    public Tokens renovar(String refreshToken) {
        var form = cliente();
        form.put("grant_type", "refresh_token");
        form.put("refresh_token", refreshToken);
        return tokens(postForm(oidc("/token"), form));
    }

    @Override
    public void sair(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) return;
        var form = cliente();
        form.put("refresh_token", refreshToken);
        int status = postForm(oidc("/logout"), form).statusCode();
        if (status != 204 && status != 400 && status != 401) throw indisponivel();
    }

    @Override
    public Optional<Conta> buscar(String email) {
        String bearer = tokenAdministrativo();
        Optional<JsonNode> usuario = buscarUsuario(email, bearer);
        if (usuario.isEmpty()) return Optional.empty();
        String id = idUsuario(usuario.get());
        var papeis = admin("GET", "/users/" + id + "/role-mappings/realm", bearer, null);
        if (papeis.statusCode() != 200) throw indisponivel();
        Set<String> perfis = new HashSet<>();
        ler(papeis.body()).forEach(papel -> perfis.add(papel.path("name").asText()));
        return Optional.of(new Conta(id, Set.copyOf(perfis)));
    }

    @Override
    public void enviarRedefinicaoSenha(String email) {
        String bearer = tokenAdministrativo();
        var usuario = buscarUsuario(email, bearer);
        if (usuario.isEmpty() || !usuario.get().path("enabled").asBoolean()) return;

        String caminho = "/users/" + idUsuario(usuario.get())
                + "/execute-actions-email?lifespan=900&client_id=arsenal-backend&redirect_uri=" + encode(recoveryLoginUrl);
        int status = admin("PUT", caminho, bearer, List.of("UPDATE_PASSWORD")).statusCode();
        if (status != 204 && status != 404) throw indisponivel();
    }

    private Optional<JsonNode> buscarUsuario(String email, String bearer) {
        var resposta = admin("GET", "/users?username=" + encode(email) + "&exact=true", bearer, null);
        if (resposta.statusCode() != 200) throw indisponivel();
        JsonNode usuarios = ler(resposta.body());
        if (!usuarios.isArray()) throw indisponivel();
        return usuarios.isEmpty() ? Optional.empty() : Optional.of(usuarios.get(0));
    }

    private String idUsuario(JsonNode usuario) {
        String id = usuario.path("id").asText();
        if (id.isBlank()) throw indisponivel();
        return id;
    }

    @Override
    public String criar(String email, String senha, String nome, String perfil) {
        if (!Set.of("ADMIN", "CLIENTE").contains(perfil)) throw new IllegalArgumentException("Perfil invalido");
        String bearer = tokenAdministrativo();
        String[] partes = nome.trim().split("\\s+", 2);
        Map<String, Object> usuario = new LinkedHashMap<>();
        usuario.put("username", email);
        usuario.put("email", email);
        usuario.put("firstName", partes[0]);
        usuario.put("lastName", partes.length > 1 ? partes[1] : partes[0]);
        usuario.put("enabled", true);
        usuario.put("credentials", List.of(Map.of("type", "password", "value", senha, "temporary", false)));
        var resposta = admin("POST", "/users", bearer, usuario);
        if (resposta.statusCode() == 409) throw new CadastroException("Este e-mail ja possui uma conta.", 409);
        if (resposta.statusCode() == 400) throw new CadastroException("Dados da conta rejeitados pelo provedor de identidade.", 400);
        if (resposta.statusCode() != 201) throw indisponivel();
        String location = resposta.headers().firstValue("Location").orElse("");
        String id = location.substring(location.lastIndexOf('/') + 1);
        if (id.isBlank()) throw indisponivel();
        try {
            var role = admin("GET", "/roles/" + perfil, bearer, null);
            if (role.statusCode() != 200) throw indisponivel();
            var vinculo = admin("POST", "/users/" + id + "/role-mappings/realm", bearer, List.of(ler(role.body())));
            if (vinculo.statusCode() != 204) throw indisponivel();
            return id;
        } catch (RuntimeException e) {
            // Se a atribuição de papel falhar, a conta recém-criada não pode ficar utilizável.
            try { admin("DELETE", "/users/" + id, bearer, null); } catch (RuntimeException ignorado) {}
            throw e;
        }
    }

    @Override
    public void atualizarEmail(String id, String email) {
        atualizar(id, Map.of("email", email, "username", email));
    }

    @Override
    public void definirAtivo(String id, boolean ativo) {
        atualizar(id, Map.of("enabled", ativo));
    }

    @Override
    public void excluir(String id) {
        int status = admin("DELETE", "/users/" + id, tokenAdministrativo(), null).statusCode();
        if (status != 204 && status != 404) throw indisponivel();
    }

    private void atualizar(String id, Map<String, Object> campos) {
        String bearer = tokenAdministrativo();
        var atual = admin("GET", "/users/" + id, bearer, null);
        if (atual.statusCode() != 200) throw indisponivel();
        ObjectNode dados = (ObjectNode) ler(atual.body());
        campos.forEach((chave, valor) -> dados.set(chave, json.valueToTree(valor)));
        int status = admin("PUT", "/users/" + id, bearer, dados).statusCode();
        if (status == 409) throw new CadastroException("Este e-mail ja possui uma conta.", 409);
        if (status != 204) throw indisponivel();
    }

    private Tokens tokens(HttpResponse<String> resposta) {
        if (resposta.statusCode() == 400 || resposta.statusCode() == 401) {
            throw new CadastroException("E-mail, senha ou sessao invalidos.", 401);
        }
        if (resposta.statusCode() != 200) throw indisponivel();
        JsonNode dados = ler(resposta.body());
        String access = dados.path("access_token").asText();
        String refresh = dados.path("refresh_token").asText();
        if (access.isBlank() || refresh.isBlank()) throw indisponivel();
        return new Tokens(access, refresh, dados.path("expires_in").asLong(), dados.path("refresh_expires_in").asLong());
    }

    private String tokenAdministrativo() {
        var resposta = postForm(oidc("/token"), Map.of(
                "grant_type", "client_credentials", "client_id", "arsenal-provisioning", "client_secret", provisionSecret));
        if (resposta.statusCode() != 200) throw indisponivel();
        String token = ler(resposta.body()).path("access_token").asText();
        if (token.isBlank()) throw indisponivel();
        return token;
    }

    private Map<String, String> cliente() {
        var form = new LinkedHashMap<String, String>();
        form.put("client_id", "arsenal-backend");
        form.put("client_secret", clientSecret);
        return form;
    }

    private String oidc(String caminho) {
        return base() + "/realms/" + realm + "/protocol/openid-connect" + caminho;
    }

    private String base() {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    private HttpResponse<String> postForm(String destino, Map<String, String> form) {
        String corpo = form.entrySet().stream()
                .map(e -> encode(e.getKey()) + "=" + encode(e.getValue()))
                .collect(Collectors.joining("&"));
        return enviar(HttpRequest.newBuilder(URI.create(destino)).timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(corpo)).build());
    }

    private HttpResponse<String> admin(String metodo, String caminho, String token, Object corpo) {
        try {
            HttpRequest.Builder req = HttpRequest.newBuilder(URI.create(base() + "/admin/realms/" + realm + caminho))
                    .timeout(Duration.ofSeconds(15)).header("Authorization", "Bearer " + token)
                    .header("Accept", "application/json");
            if (corpo != null) {
                req.header("Content-Type", "application/json");
                req.method(metodo, HttpRequest.BodyPublishers.ofString(json.writeValueAsString(corpo)));
            } else {
                req.method(metodo, HttpRequest.BodyPublishers.noBody());
            }
            return enviar(req.build());
        } catch (IOException e) {
            throw indisponivel();
        }
    }

    private HttpResponse<String> enviar(HttpRequest request) {
        try {
            return http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw indisponivel();
        } catch (IOException e) {
            throw indisponivel();
        }
    }

    private JsonNode ler(String corpo) {
        try { return json.readTree(corpo); } catch (IOException e) { throw indisponivel(); }
    }

    private static String encode(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8);
    }

    private static CadastroException indisponivel() {
        return new CadastroException("O provedor de identidade esta indisponivel. Tente novamente.", 503);
    }
}
