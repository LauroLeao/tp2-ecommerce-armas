package com.ecommerce.service;

import com.ecommerce.dto.LojaProdutoDTO;
import com.ecommerce.dto.LojaProdutoDTO.Caracteristica;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.model.Categoria;
import com.ecommerce.model.Marca;
import com.ecommerce.model.Modelo;
import com.ecommerce.model.Produto;
import com.ecommerce.model.TipoLoja;
import com.ecommerce.exception.CadastroException;
import com.ecommerce.repository.ProdutoRepository;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.Locale;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@ApplicationScoped
public class CatalogoLoja {
    // A carga inicial usa exemplos próprios do catálogo acadêmico.
    private static final List<Exemplo> EXEMPLOS = List.of(
            new Exemplo("oculos-protecao", "Óculos de proteção", "Proteção ocular",
                    "Óculos leves de lente transparente para tarefas domésticas e de oficina.",
                    59.90, "protecao-ocular.webp", List.of(
                            new Caracteristica("Lente", "Transparente"),
                            new Caracteristica("Material da lente", "Policarbonato"),
                            new Caracteristica("Armação", "Preta com abas laterais"))),
            new Exemplo("lanterna-portatil", "Lanterna portátil", "Iluminação",
                    "Lanterna de mão compacta para casa, camping e atividades ao ar livre.",
                    89.90, "iluminacao.webp", List.of(
                            new Caracteristica("Iluminação", "LED"),
                            new Caracteristica("Corpo", "Alumínio"),
                            new Caracteristica("Alimentação", "Pilhas AA"))),
            new Exemplo("protetor-auricular", "Protetor auricular", "Proteção auditiva",
                    "Protetor tipo concha com arco ajustável para tarefas em ambientes com ruído.",
                    129.90, "protecao-auditiva.webp", List.of(
                            new Caracteristica("Tipo", "Concha"),
                            new Caracteristica("Arco", "Ajustável e acolchoado"),
                            new Caracteristica("Cor", "Preto e vermelho"))),
            new Exemplo("oculos-o1", "Óculos O1", "Proteção ocular",
                    "Óculos de proteção O1 do catálogo demonstrativo.",
                    null, "protecao-ocular.webp", List.of(
                            new Caracteristica("Modelo", "O1"),
                            new Caracteristica("Categoria", "Proteção ocular"))),
            new Exemplo("lanterna-cabeca", "Lanterna de cabeça", "Iluminação",
                    "Lanterna de cabeça com faixa ajustável para camping e tarefas com as mãos livres.",
                    74.90, "iluminacao.webp", List.of(
                            new Caracteristica("Montagem", "Faixa elástica ajustável"),
                            new Caracteristica("Iluminação", "LED"))),
            new Exemplo("oculos-ambar", "Óculos de proteção âmbar", "Proteção ocular",
                    "Óculos envolventes de lente âmbar para atividades de oficina.",
                    69.90, "protecao-ocular.webp", List.of(
                            new Caracteristica("Lente", "Âmbar"),
                            new Caracteristica("Formato", "Envolvente"))),
            new Exemplo("protetor-cinza", "Protetor auricular cinza", "Proteção auditiva",
                    "Protetor auricular tipo concha com arco ajustável para uso em oficina.",
                    114.90, "protecao-auditiva.webp", List.of(
                            new Caracteristica("Tipo", "Concha"),
                            new Caracteristica("Cor", "Cinza e preto"))),
            new Exemplo("replica-cometa-a1", "Réplica de airsoft Cometa A1", TipoLoja.AIRSOFT.categoria(),
                    "Réplica esportiva no catálogo acadêmico, com modelo e preço fictícios para simular uma compra.",
                    189.90, TipoLoja.AIRSOFT.imagem(), List.of(
                            new Caracteristica("Tipo", "Réplica esportiva de airsoft"),
                            new Caracteristica("Modelo fictício", "Cometa A1"),
                            new Caracteristica("Marca fictícia", "Campo Livre")), "Campo Livre"),
            new Exemplo("replica-aurora-b2", "Réplica de airsoft Aurora B2", TipoLoja.AIRSOFT.categoria(),
                    "Exemplo de réplica esportiva com acabamento preto e dourado para a apresentação acadêmica.",
                    219.90, TipoLoja.AIRSOFT.imagem(), List.of(
                            new Caracteristica("Tipo", "Réplica esportiva de airsoft"),
                            new Caracteristica("Modelo fictício", "Aurora B2"),
                            new Caracteristica("Marca fictícia", "Campo Livre")), "Campo Livre"),
            new Exemplo("replica-trilha-b3", "Réplica de airsoft Trilha B3", TipoLoja.AIRSOFT.categoria(),
                    "Exemplo de réplica esportiva longa para a apresentação acadêmica.",
                    249.90, TipoLoja.AIRSOFT.imagem(), List.of(
                            new Caracteristica("Tipo", "Réplica esportiva de airsoft"),
                            new Caracteristica("Modelo fictício", "Trilha B3"),
                            new Caracteristica("Marca fictícia", "Campo Livre")), "Campo Livre"));

    private final ProdutoRepository produtos;

    public CatalogoLoja(ProdutoRepository produtos) {
        this.produtos = produtos;
    }

    @Transactional
    void iniciar(@Observes StartupEvent evento,
                 @ConfigProperty(name = "arsenal.loja.carga-inicial", defaultValue = "true") boolean cargaInicial) {
        if (!cargaInicial) return;
        for (Exemplo exemplo : EXEMPLOS) {
            if (produtos.find("codigoLoja", exemplo.codigo()).count() != 0) continue;
            if (exemplo.precoInicial() == null) {
                vincularOculosLegado(exemplo.codigo());
                continue;
            }
            Categoria categoria = Categoria.find("nome", exemplo.categoria()).firstResult();
            if (categoria == null) {
                categoria = new Categoria();
                categoria.nome = exemplo.categoria();
                categoria.persist();
            }
            Marca marca = Marca.find("nome", exemplo.marca()).firstResult();
            if (marca == null) {
                marca = new Marca();
                marca.nome = exemplo.marca();
                marca.persist();
            }
            Modelo modelo = Modelo.find("marca.id = ?1 and nome = ?2", marca.id, exemplo.nome()).firstResult();
            if (modelo == null) {
                modelo = new Modelo();
                modelo.marca = marca;
                modelo.nome = exemplo.nome();
                modelo.persist();
            }
            Produto produto = new Produto();
            produto.codigoLoja = exemplo.codigo();
            produto.publicadoLoja = true;
            produto.nome = exemplo.nome();
            produto.categoria = categoria;
            produto.modelo = modelo;
            produto.descricao = exemplo.descricao();
            produto.preco = exemplo.precoInicial();
            produto.estoque = 18;
            produtos.persist(produto);
        }
    }

    private void vincularOculosLegado(String codigo) {
        List<Produto> encontrados = produtos.buscarOculosO1Legado();
        if (encontrados.size() != 1) return;
        Produto original = encontrados.getFirst();
        original.codigoLoja = codigo;
        original.publicadoLoja = true;
    }

    @Transactional
    public List<LojaProdutoDTO> listar(String busca, String categoria, String ordem) {
        String termo = normalizar(busca == null ? "" : busca.strip());
        boolean incluirOculosLegado = TipoLoja.OCULAR.categoria().equalsIgnoreCase(categoria);
        return produtos.listarLoja(ordem, categoria, incluirOculosLegado).stream()
                .filter(CatalogoLoja::vinculoValido)
                .map(this::converter)
                .filter(item -> normalizar(item.nome() + " " + item.categoria() + " " + item.descricao()).contains(termo))
                .toList();
    }

    private String normalizar(String valor) {
        return Normalizer.normalize(valor.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
    }

    @Transactional
    public LojaProdutoDTO detalhe(String codigo) {
        return converter(produtoPublicado(codigo));
    }

    public Produto produtoPublicado(String codigo) {
        return buscarPublicado(codigo, LockModeType.NONE);
    }

    Produto bloquearPublicado(String codigo) {
        return buscarPublicado(codigo, LockModeType.PESSIMISTIC_WRITE);
    }

    private Produto buscarPublicado(String codigo, LockModeType bloqueio) {
        return produtos.find("codigoLoja = ?1 and publicadoLoja = true and excluidoEm is null", codigo)
                .withLock(bloqueio).firstResultOptional()
                .filter(CatalogoLoja::vinculoValido)
                .orElseThrow(() -> new ResourceNotFoundException("Item indisponível no catálogo."));
    }

    public static void definirPublicacao(Produto produto, boolean publicado) {
        TipoLoja tipo = TipoLoja.doProduto(produto);
        if (tipo == null && publicado) {
            throw new CadastroException("A publicação está disponível para categorias habilitadas no catálogo.", 409);
        }
        if (publicado && !vinculoValido(produto)) {
            produto.codigoLoja = tipo.novoCodigo();
        }
        produto.publicadoLoja = publicado;
    }

    public static boolean vinculoValido(Produto produto) {
        TipoLoja tipo = TipoLoja.doProduto(produto);
        if (tipo == null || produto.excluidoEm != null) return false;
        Exemplo fixo = exemplo(produto.codigoLoja);
        return fixo == null ? tipo.reconheceCodigo(produto.codigoLoja) : tipo.categoria().equals(fixo.categoria());
    }

    // A ficha pública usa os nomes definidos para o catálogo acadêmico.
    public String nomeSeguro(Produto produto) {
        Exemplo fixo = exemplo(produto.codigoLoja);
        if (fixo != null) return fixo.nome();
        return TipoLoja.doProduto(produto).titulo() + " · Ref. " + produto.id;
    }

    private LojaProdutoDTO converter(Produto produto) {
        Exemplo fixo = exemplo(produto.codigoLoja);
        TipoLoja tipo = TipoLoja.doProduto(produto);
        List<String> imagens = new ArrayList<>();
        if (produto.imagem != null) {
            imagens.add("/loja/catalogo/" + produto.codigoLoja + "/imagem?v=" + produto.imagem.getId());
        } else {
            String arquivo = fixo == null ? tipo.imagem() : fixo.imagem();
            imagens.add(arquivo.startsWith("/") ? arquivo : "/loja/" + arquivo);
        }
        String descricao = fixo == null ? "Item da categoria " + tipo.categoria() + "." : fixo.descricao();
        List<Caracteristica> caracteristicas = fixo == null
                ? List.of(new Caracteristica("Categoria", tipo.categoria()), new Caracteristica("Referência", produto.id.toString()))
                : fixo.caracteristicas();
        return new LojaProdutoDTO(produto.codigoLoja, nomeSeguro(produto), tipo.categoria(), descricao,
                BigDecimal.valueOf(produto.preco).setScale(2, RoundingMode.HALF_UP),
                produto.estoque, List.copyOf(imagens), caracteristicas);
    }

    public static boolean exemploInicial(String codigo) {
        return exemplo(codigo) != null;
    }

    private static Exemplo exemplo(String codigo) {
        return EXEMPLOS.stream().filter(item -> item.codigo().equals(codigo)).findFirst().orElse(null);
    }

    private record Exemplo(String codigo, String nome, String categoria, String descricao,
                           Double precoInicial, String imagem, List<Caracteristica> caracteristicas, String marca) {
        Exemplo(String codigo, String nome, String categoria, String descricao,
                Double precoInicial, String imagem, List<Caracteristica> caracteristicas) {
            this(codigo, nome, categoria, descricao, precoInicial, imagem, caracteristicas, "Arsenal Store Demo");
        }
    }
}