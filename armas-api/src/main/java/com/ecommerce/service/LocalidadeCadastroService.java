package com.ecommerce.service;

import com.ecommerce.exception.ClienteFormException;
import com.ecommerce.model.Estado;
import com.ecommerce.model.Municipio;
import com.ecommerce.repository.EstadoRepository;
import com.ecommerce.repository.MunicipioRepository;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class LocalidadeCadastroService {
    private final EstadoRepository estados;
    private final MunicipioRepository municipios;

    public LocalidadeCadastroService(EstadoRepository estados, MunicipioRepository municipios) {
        this.estados = estados;
        this.municipios = municipios;
    }

    public Municipio obterMunicipio(String codigo, String nome, String uf, String nomeEstado) {
        Municipio existente = municipios.find("codigoIbge", codigo).firstResult();
        if (existente != null) {
            if (!existente.estado.sigla.equals(uf)) {
                throw new ClienteFormException("municipioNome", "O município não pertence à UF informada.", 400);
            }
            return existente;
        }

        Estado estado = estados.find("sigla", uf).firstResult();
        if (estado == null) {
            estado = new Estado();
            estado.sigla = uf;
            estado.nome = nomeEstado.strip();
            estados.persist(estado);
        }

        Municipio municipio = new Municipio();
        municipio.codigoIbge = codigo;
        municipio.nome = nome.strip();
        municipio.estado = estado;
        municipios.persist(municipio);
        return municipio;
    }
}
