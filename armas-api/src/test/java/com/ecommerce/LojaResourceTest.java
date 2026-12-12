package com.ecommerce;

import com.ecommerce.model.Categoria;
import com.ecommerce.model.Cliente;
import com.ecommerce.model.Marca;
import com.ecommerce.model.Modelo;
import com.ecommerce.model.Produto;
import com.ecommerce.model.Usuario;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;

@QuarkusTest
class LojaResourceTest {
    @Test
    void protegeOperacoesDoClienteEFiltraCatalogoPublico() {
        QuarkusTransaction.requiringNew().run(() -> {
            Categoria vazia = new Categoria();
            vazia.nome = "Categoria vazia do catálogo";
            vazia.persist();
        });
        given().get("/loja/categorias").then().statusCode(200).body("$", hasItem("Categoria vazia do catálogo"));
        given().queryParam("categoria", "Categoria vazia do catálogo").get("/loja/catalogo")
                .then().statusCode(200).body("size()", equalTo(0));
        given().get("/loja/pedidos").then().statusCode(401);
        given().get("/loja/catalogo/fora-do-catalogo").then().statusCode(404);
        given().get("/loja/catalogo/fora-do-catalogo/imagem").then().statusCode(404);
    }

    @Test
    @TestSecurity(user = "cliente-loja-teste", roles = "CLIENTE")
    void validaCatalogoEstoqueTotalERepeticaoDoCheckout() {
        QuarkusTransaction.requiringNew().run(() -> {
            Cliente cliente = new Cliente();
            cliente.nome = "Cliente de teste da loja";
            cliente.email = "loja-cliente@teste.local";
            cliente.telefone = "62988889991";
            cliente.endereco = "Endereço de teste";
            cliente.persist();

            Usuario usuario = new Usuario();
            usuario.email = cliente.email;
            usuario.perfil = "CLIENTE";
            usuario.keycloakId = "cliente-loja-teste";
            usuario.cliente = cliente;
            usuario.persist();

            Categoria categoria = new Categoria();
            categoria.nome = "Iluminação";
            categoria.persist();

            Produto seguro = new Produto();
            seguro.nome = "Lanterna portátil";
            seguro.categoria = categoria;
            seguro.preco = 89.9;
            seguro.estoque = 2;
            seguro.codigoLoja = "lanterna-portatil";
            seguro.publicadoLoja = true;
            seguro.persist();

            Produto privado = new Produto();
            privado.nome = "Item interno";
            privado.categoria = categoria;
            privado.preco = 20.0;
            privado.estoque = 5;
            privado.persist();
        });

        given().get("/loja/catalogo").then().statusCode(200).body("size()", equalTo(1))
                .body("[0].codigo", equalTo("lanterna-portatil"));
        compra(UUID.randomUUID(), "item-interno", 1, 2000).then().statusCode(404);
        compra(UUID.randomUUID(), "lanterna-portatil", 3, 26970).then().statusCode(409);
        compra(UUID.randomUUID(), "lanterna-portatil", 1, 1).then().statusCode(409);
        UUID referencia = UUID.randomUUID();
        int id = compra(referencia, "lanterna-portatil", 1, 8990).then().statusCode(201)
                .body("status", equalTo("PENDENTE")).body("entregaLoja", equalTo("RETIRADA"))
                .extract().path("id");
        compra(referencia, "lanterna-portatil", 1, 8990).then().statusCode(201).body("id", equalTo(id));
        given().get("/loja/pedidos").then().statusCode(200).body("size()", equalTo(1)).body("[0].id", equalTo(id));
        given().get("/pedidos").then().statusCode(403);
    }

    @Test
    @TestSecurity(user = "admin-loja-teste", roles = "ADMIN")
    void publicaPeloCadastroERecusaCategoriaForaDaLoja() {
        long[] cadastro = QuarkusTransaction.requiringNew().call(() -> {
            Categoria publica = new Categoria();
            publica.nome = "Proteção auditiva";
            publica.persist();
            Categoria interna = new Categoria();
            interna.nome = "Itens de uso interno";
            interna.persist();
            Marca marca = new Marca();
            marca.nome = "Marca teste catálogo novo";
            marca.persist();
            Modelo modelo = new Modelo();
            modelo.nome = "Concha ajustável";
            modelo.marca = marca;
            modelo.persist();
            return new long[] {publica.id, interna.id, modelo.id};
        });
        var produto = new java.util.HashMap<String, Object>(Map.of(
                "nome", "Protetor auricular teste", "categoriaId", cadastro[0], "modeloId", cadastro[2],
                "preco", 79.90, "estoque", 5, "publicadoLoja", true));
        int id = given().contentType(ContentType.JSON).body(produto).post("/produtos")
                .then().statusCode(201).body("publicadoLoja", equalTo(true))
                .body("elegivelLoja", equalTo(true)).extract().path("id");
        try {
            String codigo = given().get("/produtos/" + id).then().statusCode(200).extract().path("codigoLoja");
            given().get("/loja/catalogo/" + codigo).then().statusCode(200).body("estoque", equalTo(5));
            given().contentType(ContentType.JSON).body(Map.of("publicado", false))
                    .put("/produtos/" + id + "/publicacao").then().statusCode(200);
            given().get("/loja/catalogo/" + codigo).then().statusCode(404);

            produto.put("categoriaId", cadastro[1]);
            given().contentType(ContentType.JSON).body(produto).post("/produtos").then().statusCode(409);
        } finally {
            given().delete("/produtos/" + id).then().statusCode(204);
        }
    }

    private io.restassured.response.Response compra(UUID referencia, String codigo, int quantidade, int total) {
        var itens = java.util.List.of(Map.of("codigo", codigo, "quantidade", quantidade));
        return given().contentType(ContentType.JSON)
                .body(Map.of("referencia", referencia.toString(), "entrega", "RETIRADA", "totalCentavos", total, "itens", itens))
                .post("/loja/pedidos");
    }
}
