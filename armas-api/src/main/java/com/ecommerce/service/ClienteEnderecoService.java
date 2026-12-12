package com.ecommerce.service;

import com.ecommerce.dto.ClienteEnderecoDTO.Dados;
import com.ecommerce.dto.ClienteEnderecoDTO.Resposta;
import com.ecommerce.dto.LojaCheckoutDTO;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.model.Cliente;
import com.ecommerce.model.ClienteEndereco;
import com.ecommerce.repository.ClienteEnderecoRepository;
import com.ecommerce.repository.ClienteRepository;
import com.ecommerce.service.identity.ContaService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.ForbiddenException;
import java.util.List;

@ApplicationScoped
public class ClienteEnderecoService {
    private final ContaService contas;
    private final ClienteRepository clientes;
    private final ClienteEnderecoRepository enderecos;
    private final LocalidadeCadastroService localidades;

    public ClienteEnderecoService(ContaService contas, ClienteRepository clientes,
            ClienteEnderecoRepository enderecos, LocalidadeCadastroService localidades) {
        this.contas = contas;
        this.clientes = clientes;
        this.enderecos = enderecos;
        this.localidades = localidades;
    }

    @Transactional
    public List<Resposta> listar() {
        Cliente cliente = clienteAtualBloqueado();
        inicializarPrincipal(cliente);
        return enderecos.listar(cliente.id).stream().map(Resposta::de).toList();
    }

    @Transactional
    public Resposta cadastrar(Dados dados) {
        Cliente cliente = clienteAtualBloqueado();
        inicializarPrincipal(cliente);
        ClienteEndereco endereco = new ClienteEndereco();
        endereco.cliente = cliente;
        endereco.principal = enderecos.principal(cliente.id).isEmpty();
        preencher(endereco, dados);
        enderecos.persist(endereco);
        if (endereco.principal) copiarParaCadastro(endereco);
        return Resposta.de(endereco);
    }

    @Transactional
    public Resposta editar(Long id, Dados dados) {
        ClienteEndereco endereco = buscar(id, clienteAtualBloqueado().id);
        preencher(endereco, dados);
        if (endereco.principal) copiarParaCadastro(endereco);
        return Resposta.de(endereco);
    }

    @Transactional
    public Resposta tornarPrincipal(Long id) {
        Cliente cliente = clienteAtualBloqueado();
        ClienteEndereco endereco = buscar(id, cliente.id);
        if (!endereco.principal) {
            enderecos.principal(cliente.id).ifPresent(anterior -> anterior.principal = false);
            enderecos.flush();
            endereco.principal = true;
            copiarParaCadastro(endereco);
        }
        return Resposta.de(endereco);
    }

    public String paraEntrega(Long id, Long clienteId) {
        ClienteEndereco endereco = buscar(id, clienteId);
        return new LojaCheckoutDTO.Endereco(endereco.cep, endereco.logradouro, endereco.numero,
                endereco.complemento, endereco.bairro, endereco.municipio.nome,
                endereco.municipio.estado.sigla).formatado();
    }

    // Mantém a edição do endereço principal pelos cadastros já existentes.
    public void sincronizarPrincipal(Cliente cliente) {
        if (cliente.municipio == null || vazio(cliente.logradouro) || vazio(cliente.numero) || vazio(cliente.bairro)) {
            return;
        }
        ClienteEndereco endereco = enderecos.principal(cliente.id).orElseGet(() -> {
            ClienteEndereco novo = new ClienteEndereco();
            novo.cliente = cliente;
            novo.rotulo = "Endereço do cadastro";
            novo.principal = true;
            return novo;
        });
        endereco.cep = cliente.cep;
        endereco.logradouro = cliente.logradouro;
        endereco.numero = cliente.numero;
        endereco.complemento = cliente.complemento;
        endereco.bairro = cliente.bairro;
        endereco.municipio = cliente.municipio;
        if (endereco.id == null) enderecos.persist(endereco);
    }

    private void inicializarPrincipal(Cliente cliente) {
        // O Hibernate atualiza o esquema em dev; a migração da VPS faz a carga em lote.
        if (enderecos.principal(cliente.id).isEmpty()) sincronizarPrincipal(cliente);
    }

    private Cliente clienteAtualBloqueado() {
        Cliente atual = contas.usuarioAtual().cliente;
        if (atual == null) throw new ForbiddenException("Conta sem cadastro de cliente.");
        return clientes.findByIdOptional(atual.id, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente não encontrado."));
    }

    private ClienteEndereco buscar(Long id, Long clienteId) {
        return enderecos.buscarDoCliente(id, clienteId)
                .orElseThrow(() -> new ResourceNotFoundException("Endereço não encontrado."));
    }

    private void preencher(ClienteEndereco endereco, Dados dados) {
        endereco.rotulo = dados.rotulo().strip();
        endereco.cep = dados.cep();
        endereco.logradouro = dados.logradouro().strip();
        endereco.numero = dados.numero().strip();
        endereco.complemento = dados.complemento() == null ? null : dados.complemento().strip();
        endereco.bairro = dados.bairro().strip();
        endereco.municipio = localidades.obterMunicipio(dados.municipioCodigoIbge(), dados.municipioNome(),
                dados.estadoSigla(), dados.estadoNome());
    }

    private void copiarParaCadastro(ClienteEndereco endereco) {
        Cliente cliente = endereco.cliente;
        cliente.cep = endereco.cep;
        cliente.logradouro = endereco.logradouro;
        cliente.numero = endereco.numero;
        cliente.complemento = endereco.complemento;
        cliente.bairro = endereco.bairro;
        cliente.municipio = endereco.municipio;
        cliente.endereco = endereco.logradouro + ", " + endereco.numero + " - "
                + endereco.municipio.nome + "/" + endereco.municipio.estado.sigla;
    }

    private static boolean vazio(String valor) {
        return valor == null || valor.isBlank();
    }
}
