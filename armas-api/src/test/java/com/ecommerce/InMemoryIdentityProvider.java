package com.ecommerce;

import com.ecommerce.exception.CadastroException;
import com.ecommerce.service.identity.IdentityProvider;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Alternative
@Priority(1)
@ApplicationScoped
public class InMemoryIdentityProvider implements IdentityProvider {
    private record UsuarioTeste(String id, String email, String senha, String perfil, boolean ativo) {}
    private final Map<String, UsuarioTeste> usuarios = new ConcurrentHashMap<>();
    private final Map<String, String> sessoes = new ConcurrentHashMap<>();

    @Override public Tokens entrar(String email, String senha) {
        UsuarioTeste u = usuarios.values().stream().filter(x -> x.email().equals(email)).findFirst().orElse(null);
        if (u == null || !u.ativo() || !u.senha().equals(senha)) throw invalido();
        return tokens(u.id());
    }
    @Override public Tokens renovar(String refreshToken) {
        String id = sessoes.remove(refreshToken);
        if (id == null || !usuarios.containsKey(id) || !usuarios.get(id).ativo()) throw invalido();
        return tokens(id);
    }
    @Override public void sair(String refreshToken) {
        if (refreshToken != null) sessoes.remove(refreshToken);
    }
    @Override public Optional<Conta> buscar(String email) {
        return usuarios.values().stream().filter(u -> u.email().equals(email)).findFirst()
                .map(u -> new Conta(u.id(), Set.of(u.perfil())));
    }
    @Override public void enviarRedefinicaoSenha(String email) {}

    @Override public String criar(String email, String senha, String nome, String perfil) {
        if (buscar(email).isPresent()) throw new CadastroException("Conta duplicada.", 409);
        String id = "teste-" + email;
        usuarios.put(id, new UsuarioTeste(id, email, senha, perfil, true));
        return id;
    }
    @Override public void atualizarEmail(String id, String email) {
        UsuarioTeste u = usuarios.get(id);
        usuarios.put(id, new UsuarioTeste(id, email, u.senha(), u.perfil(), u.ativo()));
    }
    @Override public void definirAtivo(String id, boolean ativo) {
        UsuarioTeste u = usuarios.get(id);
        usuarios.put(id, new UsuarioTeste(id, u.email(), u.senha(), u.perfil(), ativo));
    }
    @Override public void excluir(String id) {
        usuarios.remove(id);
        sessoes.entrySet().removeIf(e -> e.getValue().equals(id));
    }
    private Tokens tokens(String id) {
        String refresh = UUID.randomUUID().toString();
        sessoes.put(refresh, id);
        return new Tokens(UUID.randomUUID().toString(), refresh, 300, 1800);
    }
    private CadastroException invalido() { return new CadastroException("Credenciais invalidas.", 401); }
}
