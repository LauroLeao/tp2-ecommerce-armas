package com.ecommerce.resource;

import com.ecommerce.dto.ProdutoImagemDTO;
import jakarta.ws.rs.core.Response;

final class ArquivoResponse {
    private ArquivoResponse() {}

    static Response imagem(ProdutoImagemDTO arquivo, String nomeDownload) {
        Response.ResponseBuilder resposta = Response.ok(arquivo.conteudo(), arquivo.tipo())
                .header("X-Content-Type-Options", "nosniff")
                .header("Cache-Control", "no-cache");
        if (nomeDownload != null) {
            String extensao = "image/png".equals(arquivo.tipo()) ? ".png" : ".jpg";
            resposta.header("Content-Disposition", "attachment; filename=\"" + nomeDownload + extensao + "\"");
        }
        return resposta.build();
    }
}
