package com.ecommerce;

import com.ecommerce.exception.CadastroException;
import com.ecommerce.service.storage.ObjectStorage;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Alternative
@Priority(1)
@ApplicationScoped
public class InMemoryObjectStorage implements ObjectStorage {
    private final Map<String, byte[]> objetos = new ConcurrentHashMap<>();

    @Override public void salvar(String chave, byte[] conteudo, String tipo) {
        objetos.put(chave, conteudo.clone());
    }

    @Override public byte[] buscar(String chave) {
        byte[] objeto = objetos.get(chave);
        if (objeto == null) throw new CadastroException("Arquivo indisponivel.", 503);
        return objeto.clone();
    }

    @Override public void excluir(String chave) {
        objetos.remove(chave);
    }

    public boolean existe(String chave) {
        return objetos.containsKey(chave);
    }
}
