package com.ecommerce.service.storage;

public interface ObjectStorage {
    void salvar(String chave, byte[] conteudo, String tipo);
    byte[] buscar(String chave);
    void excluir(String chave);
}
