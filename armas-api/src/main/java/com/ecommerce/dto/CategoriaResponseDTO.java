package com.ecommerce.dto;

import com.ecommerce.model.Categoria;
import com.ecommerce.model.TipoLoja;

public record CategoriaResponseDTO(Long id, String nome, boolean elegivelLoja) {

    public static CategoriaResponseDTO from(Categoria categoria) {
        return new CategoriaResponseDTO(categoria.id, categoria.nome, TipoLoja.daCategoria(categoria) != null);
    }
}
