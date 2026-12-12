package com.ecommerce.model;

import java.util.Arrays;
import java.util.UUID;

/** Tipos disponíveis para o catálogo de compras simuladas. */
public enum TipoLoja {
    ILUMINACAO("ilum-", "Iluminação", "Lanterna portátil", "iluminacao.webp"),
    OCULAR("ocular-", "Proteção ocular", "Óculos de proteção", "protecao-ocular.webp"),
    AUDITIVA("audio-", "Proteção auditiva", "Protetor auricular", "protecao-auditiva.webp"),
    AIRSOFT("airsoft-", "Airsoft", "Réplica esportiva de airsoft", "airsoft-replica.jpg"),
    SIMULACRO("cena-", "Simulacros cenográficos", "Simulacro cenográfico", "/arsenal-mark.svg"),
    ESTOJO("estojo-", "Estojos", "Estojo para acessórios", "estojo-rigido.png"),
    ALVO_PAPEL("alvo-", "Alvos de papel", "Alvo circular de papel", "alvo-papel.png");

    private final String prefixo;
    private final String categoria;
    private final String titulo;
    private final String imagem;

    TipoLoja(String prefixo, String categoria, String titulo, String imagem) {
        this.prefixo = prefixo;
        this.categoria = categoria;
        this.titulo = titulo;
        this.imagem = imagem;
    }

    public String categoria() { return categoria; }
    public String titulo() { return titulo; }
    public String imagem() { return imagem; }

    public String novoCodigo() {
        return prefixo + UUID.randomUUID().toString().replace("-", "");
    }

    public boolean reconheceCodigo(String codigo) {
        return codigo != null && codigo.startsWith(prefixo)
                && codigo.substring(prefixo.length()).matches("[0-9a-f]{32}");
    }

    public static TipoLoja daCategoria(Categoria categoria) {
        if (categoria == null) return null;
        return Arrays.stream(values())
                .filter(tipo -> tipo.categoria.equalsIgnoreCase(categoria.nome))
                .findFirst().orElse(null);
    }

    public static TipoLoja doProduto(Produto produto) {
        if ("oculos-o1".equals(produto.codigoLoja) && produto.categoria != null
                && ("Acessorio".equalsIgnoreCase(produto.categoria.nome) || "Acessório".equalsIgnoreCase(produto.categoria.nome))
                && ("Oculos O1".equalsIgnoreCase(produto.nome) || "Óculos O1".equalsIgnoreCase(produto.nome))) {
            return OCULAR;
        }
        return daCategoria(produto.categoria);
    }
}