package com.ecommerce;

import com.ecommerce.model.Usuario;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@QuarkusTest
class AuthResourceTest {
    @Test
    void deveDelegarCadastroLoginRenovacaoELogoutSemPersistirSenha() {
        given().when().get("/produtos").then().statusCode(401);

        String cadastro = cadastro("conta@teste.local", "11998887766", "52998224725");
        given().contentType(ContentType.JSON).body(cadastro).when().post("/auth/cadastro")
                .then().statusCode(201).body("email", equalTo("conta@teste.local"));
        given().contentType(ContentType.JSON).body(cadastro).when().post("/auth/cadastro").then().statusCode(409);

        QuarkusTransaction.requiringNew().run(() -> {
            Usuario conta = Usuario.find("email", "conta@teste.local").firstResult();
            assertEquals("", conta.senhaHash);
            assertNotNull(conta.keycloakId);
        });

        given().contentType(ContentType.JSON).body(Map.of("email","conta@teste.local","senha","incorreta"))
                .when().post("/auth/login").then().statusCode(401);
        String refresh = given().contentType(ContentType.JSON)
                .body(Map.of("email","conta@teste.local","senha","SenhaForte123"))
                .when().post("/auth/login").then().statusCode(204)
                .header("Set-Cookie", containsString("HttpOnly"))
                .extract().cookie("arsenal_refresh");
        assertNotNull(refresh);
        String novo = given().cookie("arsenal_refresh", refresh).contentType(ContentType.JSON).body("{}")
                .when().post("/auth/refresh").then().statusCode(204).extract().cookie("arsenal_refresh");
        given().cookie("arsenal_refresh", refresh).contentType(ContentType.JSON).body("{}")
                .when().post("/auth/refresh").then().statusCode(401);
        given().cookie("arsenal_refresh", novo).contentType(ContentType.JSON).body("{}")
                .when().post("/auth/logout").then().statusCode(204);
        given().cookie("arsenal_refresh", novo).contentType(ContentType.JSON).body("{}")
                .when().post("/auth/refresh").then().statusCode(401);
    }

    @Test
    @TestSecurity(user = "teste-perfil@teste.local", roles = "CLIENTE")
    void deveConsultarSomenteMinhaContaEImpedirAcessoAdministrativo() {
        given().contentType(ContentType.JSON).body(cadastro("perfil@teste.local", "11998887765", "45378260108"))
                .when().post("/auth/cadastro").then().statusCode(201);
        given().when().get("/auth/me").then().statusCode(200).body("perfil", equalTo("CLIENTE"))
                .body("email", equalTo("perfil@teste.local"));
        given().when().get("/painel/cliente").then().statusCode(200).body("pedidos", equalTo(0));
        given().when().get("/produtos").then().statusCode(403);
        given().when().get("/painel/admin").then().statusCode(403);
        given().when().get("/clientes").then().statusCode(403);
    }

    private String cadastro(String email, String telefone, String cpf) {
        return """
                {"cliente":{"nome":"Cliente da Conta","email":"%s","telefone":"%s",
                 "cpf":"%s","cep":"01001000","logradouro":"Praca da Se","numero":"10",
                 "bairro":"Se","municipioNome":"Sao Paulo","municipioCodigoIbge":"3550308",
                 "estadoSigla":"SP","estadoNome":"Sao Paulo"},"senha":"SenhaForte123"}
                """.formatted(email, telefone, cpf);
    }
}
