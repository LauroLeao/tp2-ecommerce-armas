package com.ecommerce.service.impl;

import com.ecommerce.dto.ProdutoRequestDTO;
import com.ecommerce.dto.ProdutoResponseDTO;
import com.ecommerce.dto.ProdutoImagemDTO;
import com.ecommerce.dto.PageResponse;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.model.Categoria;
import com.ecommerce.model.Produto;
import com.ecommerce.model.ProdutoImagem;
import com.ecommerce.model.Modelo;
import com.ecommerce.model.Fornecedor;
import com.ecommerce.exception.CadastroException;
import com.ecommerce.repository.CategoriaRepository;
import com.ecommerce.repository.PedidoRepository;
import com.ecommerce.repository.ProdutoRepository;
import com.ecommerce.repository.ModeloRepository;
import com.ecommerce.repository.FornecedorRepository;
import com.ecommerce.service.CatalogoLoja;
import com.ecommerce.service.ProdutoService;
import com.ecommerce.service.ProdutoImagemValidator;
import com.ecommerce.service.storage.ArquivoStorageService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.time.Instant;

@ApplicationScoped
public class ProdutoServiceImpl implements ProdutoService {

    private final ProdutoRepository repository;
    private final PedidoRepository pedidos;
    private final CategoriaRepository categoriaRepository;
    private final ModeloRepository modeloRepository;
    private final FornecedorRepository fornecedorRepository;
    private final ProdutoImagemValidator imagemValidator;
    private final ArquivoStorageService arquivos;

    public ProdutoServiceImpl(ProdutoRepository repository, CategoriaRepository categoriaRepository,
            ModeloRepository modeloRepository, FornecedorRepository fornecedorRepository,
            ProdutoImagemValidator imagemValidator, ArquivoStorageService arquivos, PedidoRepository pedidos) {
        this.repository = repository;
        this.pedidos = pedidos;
        this.categoriaRepository = categoriaRepository;
        this.modeloRepository = modeloRepository;
        this.fornecedorRepository = fornecedorRepository;
        this.imagemValidator = imagemValidator;
        this.arquivos = arquivos;
    }

    @Override
    public PageResponse<ProdutoResponseDTO> listar(String nome, int page, int pageSize) {
        return PageResponse.of(
                repository.buscarPorNome(nome, page, pageSize),
                page,
                pageSize,
                repository.contarPorNome(nome),
                ProdutoResponseDTO::from);
    }

    @Override
    public ProdutoResponseDTO buscarPorId(Long id) {
        return ProdutoResponseDTO.from(encontrarProduto(id));
    }

    @Override
    @Transactional
    public ProdutoImagemDTO buscarImagem(Long id) {
        ProdutoImagem imagem = encontrarProduto(id).imagem;
        if (imagem == null) {
            throw new ResourceNotFoundException("Imagem do produto nao encontrada");
        }
        return new ProdutoImagemDTO(arquivos.recuperar(imagem.objectKey, imagem.conteudo), imagem.tipo);
    }

    @Override
    @Transactional
    public ProdutoResponseDTO cadastrar(ProdutoRequestDTO dados) {
        Produto produto = new Produto();
        preencher(produto, dados);
        repository.persist(produto);
        repository.flush();
        return ProdutoResponseDTO.from(produto);
    }

    @Override
    @Transactional
    public ProdutoResponseDTO editar(Long id, ProdutoRequestDTO dados) {
        Produto produto = bloquearProduto(id);
        preencher(produto, dados);
        repository.flush();
        return ProdutoResponseDTO.from(produto);
    }

    @Override
    @Transactional
    public ProdutoResponseDTO alterarPublicacaoLoja(Long id, boolean publicado) {
        Produto produto = bloquearProduto(id);
        CatalogoLoja.definirPublicacao(produto, publicado);
        return ProdutoResponseDTO.from(produto);
    }

    @Override
    @Transactional
    public void excluir(Long id) {
        Produto produto = bloquearProduto(id);
        if (pedidos.temProdutoEmPedidoPendente(id)) {
            throw new CadastroException("O produto está em um pedido pendente. Confirme ou cancele o pedido antes de excluir.", 409);
        }
        if (produto.imagem != null) arquivos.excluirAposCommit(produto.imagem.objectKey);
        if (pedidos.temProdutoNoHistorico(id) || CatalogoLoja.exemploInicial(produto.codigoLoja)) {
            produto.excluidoEm = Instant.now();
            produto.publicadoLoja = false;
            produto.imagem = null;
        } else {
            repository.delete(produto);
        }
    }

    private Produto encontrarProduto(Long id) {
        return repository.buscarAtivo(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produto nao encontrado"));
    }

    private Produto bloquearProduto(Long id) {
        return repository.bloquearAtivo(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produto nao encontrado"));
    }

    private void preencher(Produto produto, ProdutoRequestDTO dados) {
        Categoria categoria = categoriaRepository.findByIdOptional(dados.categoriaId())
                .orElseThrow(() -> new ResourceNotFoundException("Categoria nao encontrada"));
        Modelo modelo = modeloRepository.findByIdOptional(dados.modeloId())
                .orElseThrow(() -> new ResourceNotFoundException("Modelo nao encontrado"));
        Fornecedor fornecedor = dados.fornecedorId() == null ? null
                : fornecedorRepository.findByIdOptional(dados.fornecedorId())
                        .orElseThrow(() -> new ResourceNotFoundException("Fornecedor nao encontrado"));
        if (fornecedor != null && !modelo.marca.id.equals(fornecedor.marca.id)) {
            throw new CadastroException("Modelo e fornecedor devem pertencer a mesma marca.", 400);
        }
        ProdutoImagem novaImagem = imagemValidator.validar(dados.imagemBase64(), dados.removerImagem());
        produto.nome = dados.nome();
        produto.descricao = dados.descricao();
        produto.preco = dados.preco();
        produto.estoque = dados.estoque();
        produto.categoria = categoria;
        produto.modelo = modelo;
        produto.fornecedor = fornecedor;
        if (dados.publicadoLoja() != null) {
            CatalogoLoja.definirPublicacao(produto, dados.publicadoLoja());
        } else if (Boolean.TRUE.equals(produto.publicadoLoja) && !CatalogoLoja.vinculoValido(produto)) {
            CatalogoLoja.definirPublicacao(produto, false);
        }
        if (dados.removerImagem() || novaImagem != null) {
            if (produto.imagem != null) arquivos.excluirAposCommit(produto.imagem.objectKey);
            if (novaImagem != null) {
                novaImagem.objectKey = arquivos.salvar("produtos", novaImagem.conteudo, novaImagem.tipo);
                novaImagem.conteudo = new byte[0];
            }
            produto.imagem = novaImagem;
        }
    }
}
