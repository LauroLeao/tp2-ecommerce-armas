package com.ecommerce.dto;

import com.ecommerce.model.ClienteEndereco;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class ClienteEnderecoDTO {
    private ClienteEnderecoDTO() {}

    public record Dados(
            @NotBlank @Size(max = 40) String rotulo,
            @Pattern(regexp = "\\d{8}") String cep,
            @NotBlank @Size(max = 120) String logradouro,
            @NotBlank @Size(max = 20) String numero,
            @Size(max = 120) String complemento,
            @NotBlank @Size(max = 100) String bairro,
            @NotBlank @Size(max = 100) String municipioNome,
            @NotBlank @Pattern(regexp = "\\d{7}") String municipioCodigoIbge,
            @NotBlank @Pattern(regexp = "[A-Z]{2}") String estadoSigla,
            @NotBlank @Size(max = 80) String estadoNome) {}

    public record Resposta(Long id, boolean principal, String rotulo, String cep, String logradouro,
            String numero, String complemento, String bairro, String municipioNome,
            String municipioCodigoIbge, String estadoSigla, String estadoNome) {
        public static Resposta de(ClienteEndereco endereco) {
            var municipio = endereco.municipio;
            return new Resposta(endereco.id, endereco.principal, endereco.rotulo, endereco.cep,
                    endereco.logradouro, endereco.numero, endereco.complemento, endereco.bairro,
                    municipio.nome, municipio.codigoIbge, municipio.estado.sigla, municipio.estado.nome);
        }
    }
}
