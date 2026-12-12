package com.ecommerce.repository;

import com.ecommerce.model.Produto;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.hibernate.orm.panache.PanacheQuery;
import io.quarkus.panache.common.Page;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@ApplicationScoped
public class ProdutoRepository implements PanacheRepository<Produto> {
    private static final String ATIVOS = "excluidoEm is null";

    public Optional<Produto> buscarAtivo(Long id) {
        return findByIdOptional(id).filter(produto -> produto.excluidoEm == null);
    }

    public Optional<Produto> bloquearAtivo(Long id) {
        return findByIdOptional(id, LockModeType.PESSIMISTIC_WRITE).filter(produto -> produto.excluidoEm == null);
    }

    public long contarAtivos() {
        return count(ATIVOS);
    }

    public long contarAtivosSemEstoque() {
        return count(ATIVOS + " and estoque <= 0");
    }

    public List<Produto> buscarPorNome(String nome, int page, int pageSize) {
        return consultaPorNome(nome).page(Page.of(page, pageSize)).list();
    }

    public long contarPorNome(String nome) {
        return consultaPorNome(nome).count();
    }

    public List<Produto> buscarOculosO1Legado() {
        return find("""
                excluidoEm is null and codigoLoja is null and modelo is null
                and lower(nome) in ('oculos o1', 'óculos o1')
                and lower(categoria.nome) in ('acessorio', 'acessório')
                """).list();
    }

    public List<Produto> listarLoja(String ordem, String categoria, boolean incluirOculosLegado) {
        String ordenacao = switch (ordem == null ? "" : ordem) {
            case "menor" -> "preco asc, id";
            case "maior" -> "preco desc, id";
            default -> "id";
        };
        String publicados = ATIVOS + " and codigoLoja is not null and publicadoLoja = true";
        if (categoria == null || categoria.isBlank()) {
            return find(publicados + " order by " + ordenacao).list();
        }
        // O item legado usa Acessório no cadastro e Proteção ocular na vitrine.
        String filtro = incluirOculosLegado ? "(lower(categoria.nome) = ?1 or codigoLoja = 'oculos-o1')"
                : "lower(categoria.nome) = ?1";
        return find(publicados + " and " + filtro + " order by " + ordenacao,
                categoria.toLowerCase(Locale.ROOT)).list();
    }

    private PanacheQuery<Produto> consultaPorNome(String nome) {
        if (nome == null || nome.isBlank()) {
            return find(ATIVOS + " order by id");
        }
        return find(ATIVOS + " and lower(nome) like ?1 order by id", "%" + nome.trim().toLowerCase(Locale.ROOT) + "%");
    }
}
