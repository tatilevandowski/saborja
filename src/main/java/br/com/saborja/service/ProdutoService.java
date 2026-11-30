package br.com.saborja.service;

import br.com.saborja.domain.exception.ConflitoException;
import br.com.saborja.domain.exception.RecursoNaoEncontradoException;
import br.com.saborja.domain.model.Produto;
import br.com.saborja.domain.model.Restaurante;
import br.com.saborja.dto.ProdutoRequest;
import br.com.saborja.dto.ProdutoResponse;
import br.com.saborja.repository.ItemPedidoRepository;
import br.com.saborja.repository.ProdutoRepository;
import br.com.saborja.security.SecurityUtils;
import br.com.saborja.security.UsuarioAutenticado;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/** CRUD do cardápio (RF06) e cardápio público (RF07). */
@Service
public class ProdutoService {

    private final ProdutoRepository produtoRepository;
    private final ItemPedidoRepository itemPedidoRepository;
    private final RestauranteService restauranteService;

    public ProdutoService(ProdutoRepository produtoRepository, ItemPedidoRepository itemPedidoRepository,
                          RestauranteService restauranteService) {
        this.produtoRepository = produtoRepository;
        this.itemPedidoRepository = itemPedidoRepository;
        this.restauranteService = restauranteService;
    }

    /**
     * Cardápio do restaurante. O público vê só os disponíveis; o responsável pode pedir
     * {@code incluirIndisponiveis=true} para gerenciar o cardápio completo.
     */
    @Transactional(readOnly = true)
    public List<ProdutoResponse> listar(Long restauranteId, boolean incluirIndisponiveis) {
        Restaurante r = restauranteService.carregar(restauranteId);
        if (incluirIndisponiveis) {
            UsuarioAutenticado u = SecurityUtils.usuarioAtualOpcional()
                    .orElseThrow(() -> new AccessDeniedException("Faça login para ver o cardápio completo."));
            if (!u.isAdmin() && !Permissoes.ehResponsavel(r, u)) {
                throw new AccessDeniedException("Só o responsável vê produtos indisponíveis.");
            }
            return produtoRepository.findByRestauranteIdOrderByNomeAsc(restauranteId).stream()
                    .map(DtoMapper::produto).toList();
        }
        return produtoRepository.findByRestauranteIdAndDisponivelTrueOrderByNomeAsc(restauranteId).stream()
                .map(DtoMapper::produto).toList();
    }

    @Transactional(readOnly = true)
    public ProdutoResponse buscar(Long restauranteId, Long produtoId) {
        return DtoMapper.produto(carregar(restauranteId, produtoId));
    }

    @Transactional
    public ProdutoResponse criar(Long restauranteId, ProdutoRequest req) {
        Restaurante r = restauranteService.carregar(restauranteId);
        Permissoes.exigirResponsavel(r);
        Produto produto = new Produto(req.nome().trim(), Formatos.vazioParaNulo(req.descricao()), req.preco());
        produto.setImagemUrl(Formatos.vazioParaNulo(req.imagemUrl()));
        produto.alterarDisponibilidade(req.disponivel() == null || req.disponivel());
        r.adicionarProduto(produto);
        return DtoMapper.produto(produtoRepository.save(produto));
    }

    @Transactional
    public ProdutoResponse atualizar(Long restauranteId, Long produtoId, ProdutoRequest req) {
        Produto produto = carregar(restauranteId, produtoId);
        Permissoes.exigirResponsavel(produto.getRestaurante());
        produto.setNome(req.nome().trim());
        produto.setDescricao(Formatos.vazioParaNulo(req.descricao()));
        produto.setPreco(req.preco()); // pedidos antigos mantêm o preço gravado em ItemPedido
        produto.setImagemUrl(Formatos.vazioParaNulo(req.imagemUrl()));
        if (req.disponivel() != null) {
            produto.alterarDisponibilidade(req.disponivel());
        }
        return DtoMapper.produto(produto);
    }

    @Transactional
    public ProdutoResponse alterarDisponibilidade(Long restauranteId, Long produtoId, boolean disponivel) {
        Produto produto = carregar(restauranteId, produtoId);
        Permissoes.exigirResponsavel(produto.getRestaurante());
        produto.alterarDisponibilidade(disponivel);
        return DtoMapper.produto(produto);
    }

    /** Exclui o produto. Se ele já aparece em pedidos, deve ser marcado como indisponível. */
    @Transactional
    public void remover(Long restauranteId, Long produtoId) {
        Produto produto = carregar(restauranteId, produtoId);
        Restaurante r = produto.getRestaurante();
        Permissoes.exigirResponsavel(r);
        if (itemPedidoRepository.existsByProdutoId(produtoId)) {
            throw new ConflitoException("Este produto já foi pedido e não pode ser excluído; "
                    + "marque-o como indisponível.");
        }
        r.removerProduto(produto); // orphanRemoval apaga o registro
    }

    private Produto carregar(Long restauranteId, Long produtoId) {
        return produtoRepository.findById(produtoId)
                .filter(p -> Objects.equals(p.getRestaurante().getId(), restauranteId))
                .orElseThrow(() -> RecursoNaoEncontradoException.de("Produto", produtoId));
    }
}
