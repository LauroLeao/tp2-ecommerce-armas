package com.ecommerce.service.identity;

import java.util.Optional;
import java.util.Set;

public interface IdentityProvider {
    record Tokens(String accessToken, String refreshToken, long expiresIn, long refreshExpiresIn) {}
    record Conta(String id, Set<String> perfis) {}

    Tokens entrar(String email, String senha);
    Tokens renovar(String refreshToken);
    void sair(String refreshToken);
    Optional<Conta> buscar(String email);
    void enviarRedefinicaoSenha(String email);
    String criar(String email, String senha, String nome, String perfil);
    void atualizarEmail(String id, String email);
    void definirAtivo(String id, boolean ativo);
    void excluir(String id);
}
