package com.ecommerce;

import com.ecommerce.model.Categoria;
import com.ecommerce.model.Cliente;
import com.ecommerce.model.ClienteEndereco;
import com.ecommerce.model.Estado;
import com.ecommerce.model.Municipio;
import com.ecommerce.model.Produto;
import com.ecommerce.model.Usuario;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.restassured.http.ContentType;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;

@QuarkusTest
class ClienteEnderecoResourceTest {
    private static final String ENDERECOS = "/auth/me/enderecos";
    private static final String CODIGO_PRODUTO = "ocular-8307a061dc984343a052c24a8d769638";

    @AfterEach
    void retirarProdutoDeTesteDoCatalogo() {
        QuarkusTransaction.requiringNew().run(() ->
                Produto.update("publicadoLoja = false where codigoLoja = ?1", CODIGO_PRODUTO));
    }

    @Test
    void exigeAutenticacao() {
        given().get(ENDERECOS).then().statusCode(401);
    }

    @Test
    @TestSecurity(user = "admin-enderecos", roles = "ADMIN")
    void restringeAListaAoCliente() {
        given().get(ENDERECOS).then().statusCode(403);
    }

    @Test
    @TestSecurity(user = "cliente-enderecos", roles = "CLIENTE")
    void reaproveitaPrincipalEGravaEnderecoDoPedido() {
        QuarkusTransaction.requiringNew().run(() -> {
            Estado estado = new Estado();
            estado.sigla = "SC";
            estado.nome = "Santa Catarina";
            estado.persist();
            Municipio municipio = new Municipio();
            municipio.nome = "Florianópolis";
            municipio.codigoIbge = "4205407";
            municipio.estado = estado;
            municipio.persist();
            Cliente cliente = cliente("cliente-enderecos", "48999123456");
            cliente.logradouro = "Rua do endereço atual";
            cliente.numero = "14";
            cliente.bairro = "Centro";
            cliente.municipio = municipio;

            Cliente outro = cliente("cliente-enderecos-outro", "48999123457");
            ClienteEndereco privado = new ClienteEndereco();
            privado.cliente = outro;
            privado.rotulo = "Endereço de outra conta";
            privado.principal = true;
            privado.logradouro = "Rua privada";
            privado.numero = "10";
            privado.bairro = "Centro";
            privado.municipio = municipio;
            privado.persist();

            Categoria categoria = new Categoria();
            categoria.nome = "Proteção ocular";
            categoria.persist();
            Produto produto = new Produto();
            produto.nome = "Óculos de proteção para teste de entrega";
            produto.categoria = categoria;
            produto.preco = 30.0;
            produto.estoque = 5;
            produto.codigoLoja = CODIGO_PRODUTO;
            produto.publicadoLoja = true;
            produto.persist();
        });

        int principal = given().get(ENDERECOS).then().statusCode(200)
                .body("size()", equalTo(1)).body("[0].principal", equalTo(true))
                .body("[0].logradouro", equalTo("Rua do endereço atual")).extract().path("[0].id");

        var dados = new HashMap<String, String>(Map.of(
                "rotulo", "Trabalho", "logradouro", "Rua do escritório", "numero", "28",
                "bairro", "Centro", "municipioNome", "Florianópolis", "municipioCodigoIbge", "4205407",
                "estadoSigla", "SC", "estadoNome", "Santa Catarina"));
        dados.put("rotulo", " ");
        given().contentType(ContentType.JSON).body(dados).post(ENDERECOS).then().statusCode(400);
        dados.put("rotulo", "Trabalho");
        int trabalho = given().contentType(ContentType.JSON).body(dados).post(ENDERECOS).then().statusCode(201)
                .body("principal", equalTo(false)).extract().path("id");

        given().get(ENDERECOS).then().statusCode(200).body("size()", equalTo(2))
                .body("[0].id", equalTo(principal)).body("[1].id", equalTo(trabalho));
        long privado = QuarkusTransaction.requiringNew().call(() ->
                ClienteEndereco.<ClienteEndereco>find(
                        "rotulo", "Endereço de outra conta").firstResult().id);
        given().contentType(ContentType.JSON).body(dados).put(ENDERECOS + "/" + privado).then().statusCode(404);
        given().put(ENDERECOS + "/" + privado + "/principal").then().statusCode(404);
        comprar(privado).then().statusCode(404);

        comprar(trabalho).then().statusCode(201).body("enderecoEntrega", containsString("Rua do escritório, 28"));
        dados.put("logradouro", "Rua do novo escritório");
        given().contentType(ContentType.JSON).body(dados).put(ENDERECOS + "/" + trabalho).then().statusCode(200);
        given().put(ENDERECOS + "/" + trabalho + "/principal").then().statusCode(200).body("principal", equalTo(true));
        given().get(ENDERECOS).then().statusCode(200).body("[0].id", equalTo(trabalho))
                .body("[1].principal", equalTo(false));
        given().get("/auth/me/cliente").then().statusCode(200).body("logradouro", equalTo("Rua do novo escritório"));
        given().get("/loja/pedidos").then().statusCode(200).body("[0].enderecoEntrega", containsString("Rua do escritório, 28"))
                .body("[0].enderecoEntrega", not(containsString("novo")));
    }

    private io.restassured.response.Response comprar(long enderecoId) {
        return given().contentType(ContentType.JSON).body(Map.of(
                "referencia", UUID.randomUUID(), "entrega", "PADRAO", "totalCentavos", 4290,
                "enderecoId", enderecoId, "itens", List.of(Map.of("codigo", CODIGO_PRODUTO, "quantidade", 1))
        )).post("/loja/pedidos");
    }

    private Cliente cliente(String chave, String telefone) {
        Cliente cliente = new Cliente();
        cliente.nome = chave;
        cliente.email = chave + "@teste.local";
        cliente.telefone = telefone;
        cliente.endereco = "Endereço anterior";
        cliente.persist();
        Usuario usuario = new Usuario();
        usuario.email = cliente.email;
        usuario.perfil = "CLIENTE";
        usuario.keycloakId = chave;
        usuario.cliente = cliente;
        usuario.persist();
        return cliente;
    }
}
