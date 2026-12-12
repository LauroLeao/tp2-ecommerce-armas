package com.ecommerce.dto;

import java.math.BigDecimal;
import java.util.List;

public record LojaProdutoDTO(
        String codigo, String nome, String categoria, String descricao,
        BigDecimal preco, int estoque, List<String> imagens, List<Caracteristica> caracteristicas) {

    public record Caracteristica(String titulo, String valor) {}
}