package com.ecommerce.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.UUID;

public record LojaCheckoutDTO(
        @NotNull UUID referencia,
        @Valid Endereco endereco,
        @Positive Long enderecoId,
        @NotNull Entrega entrega,
        @NotNull @PositiveOrZero Long totalCentavos,
        @NotEmpty @Size(max = 20) List<@NotNull @Valid Item> itens) {

    public record Item(@NotBlank @Size(max = 40) String codigo, @Min(1) @Max(99) int quantidade) {}

    public record Endereco(
            @Pattern(regexp = "\\d{8}") String cep,
            @NotBlank @Size(max = 120) String logradouro,
            @NotBlank @Size(max = 20) String numero,
            @Size(max = 120) String complemento,
            @NotBlank @Size(max = 100) String bairro,
            @NotBlank @Size(max = 100) String municipio,
            @NotBlank @Pattern(regexp = "AC|AL|AP|AM|BA|CE|DF|ES|GO|MA|MT|MS|MG|PA|PB|PR|PE|PI|RJ|RN|RS|RO|RR|SC|SP|SE|TO") String uf) {

        public String formatado() {
            String adicional = complemento == null || complemento.isBlank() ? "" : ", " + complemento.strip();
            return logradouro.strip() + ", " + numero.strip() + adicional + " · " + bairro.strip()
                    + " · " + municipio.strip() + "/" + uf + (cep == null ? "" : " · CEP " + cep);
        }
    }

    public enum Entrega {
        RETIRADA(0), PADRAO(1290);

        private final int centavos;
        Entrega(int centavos) { this.centavos = centavos; }
        public int centavos() { return centavos; }
    }
}