
package br.com.saborja.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import br.com.saborja.domain.enums.StatusPedido;
import br.com.saborja.domain.exception.ConflitoException;
import br.com.saborja.domain.exception.RecursoNaoEncontradoException;
import br.com.saborja.domain.model.Categoria;
import br.com.saborja.domain.model.Endereco;
import br.com.saborja.domain.model.Restaurante;
import br.com.saborja.domain.model.Usuario;
import br.com.saborja.dto.*;
import br.com.saborja.repository.AvaliacaoRepository;
import br.com.saborja.repository.PedidoRepository;
import br.com.saborja.repository.RestauranteRepository;
import br.com.saborja.repository.UsuarioRepository;
import br.com.saborja.security.SecurityUtils;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Cadastro de restaurantes, busca pública e pedidos recebidos (RF04, RF07, RF14).
 */
@Service
public class RestauranteService {

    private final RestauranteRepository restauranteRepository;
    private final UsuarioRepository usuarioRepository;
    private final CategoriaService categoriaService;
    private final AvaliacaoRepository avaliacaoRepository;
    private final PedidoRepository pedidoRepository;

    public RestauranteService(RestauranteRepository restauranteRepository, UsuarioRepository usuarioRepository,
                              CategoriaService categoriaService, AvaliacaoRepository avaliacaoRepository,
                              PedidoRepository pedidoRepository) {
        this.restauranteRepository = restauranteRepository;
        this.usuarioRepository = usuarioRepository;
        this.categoriaService = categoriaService;
        this.avaliacaoRepository = avaliacaoRepository;
        this.pedidoRepository = pedidoRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<RestauranteResponse> listar(String nome, Long categoriaId, boolean apenasAbertos,
                                                    Pageable pageable) {
        String filtroNome = nome == null ? "" : nome.trim();
        long filtroCategoria = categoriaId == null ? 0L : categoriaId;
        return PageResponse.de(restauranteRepository.buscar(filtroNome, filtroCategoria, apenasAbertos, pageable)
                .map(this::paraResponse));
    }

    @Transactional(readOnly = true)
    public RestauranteResponse buscar(Long id) {
        return paraResponse(carregar(id));
    }

    /** Restaurantes sob responsabilidade do usuário logado. */
    @Transactional(readOnly = true)
    public List<RestauranteResponse> meus() {
        return restauranteRepository.findByResponsavelId(SecurityUtils.usuarioAtual().id()).stream()
                .map(this::paraResponse).toList();
    }

    @Transactional
    public RestauranteResponse criar(RestauranteRequest req) {
        Long uid = SecurityUtils.usuarioAtual().id();
        Usuario responsavel = usuarioRepository.findById(uid)
                .orElseThrow(() -> RecursoNaoEncontradoException.de("Usuário", uid));
        String cnpj = Formatos.cnpj(req.cnpj().trim());
        if (restauranteRepository.existsByCnpj(cnpj)) {
            throw new ConflitoException("Já existe um restaurante com o CNPJ " + cnpj + ".");
        }
        Endereco endereco = new Endereco();
        EnderecoService.preencher(endereco, req.endereco());
        Restaurante r = new Restaurante(req.nomeFantasia().trim(), cnpj, Formatos.vazioParaNulo(req.telefone()),
                req.taxaEntrega(), req.tempoMedioPreparoMin(), responsavel, endereco);
        definirCategorias(r, req.categoriaIds());
        return paraResponse(restauranteRepository.save(r));
    }

    @Transactional
    public RestauranteResponse atualizar(Long id, RestauranteRequest req) {
        Restaurante r = carregar(id);
        Permissoes.exigirResponsavel(r);
        String cnpj = Formatos.cnpj(req.cnpj().trim());
        restauranteRepository.findByCnpj(cnpj)
                .filter(outro -> !Objects.equals(outro.getId(), id))
                .ifPresent(outro -> {
                    throw new ConflitoException("Já existe um restaurante com o CNPJ " + cnpj + ".");
                });
        r.setNomeFantasia(req.nomeFantasia().trim());
        r.setCnpj(cnpj);
        r.setTelefone(Formatos.vazioParaNulo(req.telefone()));
        r.setTaxaEntrega(req.taxaEntrega());
        r.setTempoMedioPreparoMin(req.tempoMedioPreparoMin());
        EnderecoService.preencher(r.getEndereco(), req.endereco());
        definirCategorias(r, req.categoriaIds());
        return paraResponse(r);
    }

    /** Exclui o restaurante com seu cardápio. Restaurantes com pedidos devem apenas ser fechados. */
    @Transactional
    public void remover(Long id) {
        Restaurante r = carregar(id);
        Permissoes.exigirResponsavel(r);
        if (pedidoRepository.existsByRestauranteId(id)) {
            throw new ConflitoException("O restaurante possui pedidos registrados; feche-o em vez de excluí-lo.");
        }
        for (Categoria c : new ArrayList<>(r.getCategorias())) {
            r.removerCategoria(c);
        }
        restauranteRepository.delete(r);
    }

    @Transactional
    public RestauranteResponse alterarAbertura(Long id, boolean aberto) {
        Restaurante r = carregar(id);
        Permissoes.exigirResponsavel(r);
        if (aberto) {
            r.abrir();
        } else {
            r.fechar();
        }
        return paraResponse(r);
    }

    @Transactional(readOnly = true)
    public List<AvaliacaoResponse> avaliacoes(Long id) {
        carregar(id);
        return avaliacaoRepository.findByPedidoRestauranteIdOrderByDataAvaliacaoDesc(id).stream()
                .map(DtoMapper::avaliacao).toList();
    }

    /** RF14 — pedidos recebidos, com filtro opcional de status e período. */
    @Transactional(readOnly = true)
    public List<PedidoResponse> pedidos(Long id, StatusPedido status, LocalDate inicio, LocalDate fim) {
        Restaurante r = carregar(id);
        Permissoes.exigirResponsavel(r);
        LocalDateTime de = (inicio == null ? LocalDate.of(2000, 1, 1) : inicio).atStartOfDay();
        LocalDateTime ate = (fim == null ? LocalDate.now().plusDays(1) : fim).atTime(LocalTime.MAX);
        return pedidoRepository.findByRestauranteIdAndDataHoraBetweenOrderByDataHoraDesc(id, de, ate).stream()
                .filter(p -> status == null || p.getStatus() == status)
                .map(DtoMapper::pedido)
                .toList();
    }

    /** RF15 — relatório de vendas dos pedidos entregues no período. */
    @Transactional(readOnly = true)
    public RelatorioVendasResponse relatorioVendas(Long id, LocalDate inicio, LocalDate fim) {
        Restaurante r = carregar(id);
        Permissoes.exigirResponsavel(r);

        LocalDate hoje = LocalDate.now();
        LocalDate de = inicio == null ? hoje.withDayOfMonth(1) : inicio;
        LocalDate ate = fim == null ? hoje : fim;

        if (de.isAfter(ate)) {
            throw new IllegalArgumentException(
                    "A data inicial não pode ser posterior à data final.");
        }

        LocalDateTime dataInicio = de.atStartOfDay();
        LocalDateTime dataFim = ate.atTime(LocalTime.MAX);

        long quantidade = pedidoRepository.countByRestauranteIdAndStatusAndDataHoraBetween(
                id, StatusPedido.ENTREGUE, dataInicio, dataFim);

        BigDecimal faturamento = pedidoRepository.somarFaturamento(
                id, dataInicio, dataFim);

        if (faturamento == null) {
            faturamento = BigDecimal.ZERO;
        }

        BigDecimal ticketMedio = quantidade == 0
                ? BigDecimal.ZERO
                : faturamento.divide(
                        BigDecimal.valueOf(quantidade), 2, RoundingMode.HALF_UP);

        return new RelatorioVendasResponse(
                id, de, ate, quantidade, faturamento, ticketMedio);
    }

    public Restaurante carregar(Long id) {
        return restauranteRepository.findById(id)
                .orElseThrow(() -> RecursoNaoEncontradoException.de("Restaurante", id));
    }

    private void definirCategorias(Restaurante r, Set<Long> categoriaIds) {
        for (Categoria c : new ArrayList<>(r.getCategorias())) {
            r.removerCategoria(c);
        }
        if (categoriaIds != null) {
            categoriaIds.forEach(cid -> r.adicionarCategoria(categoriaService.carregar(cid)));
        }
    }

    private RestauranteResponse paraResponse(Restaurante r) {
        return DtoMapper.restaurante(r, avaliacaoRepository.calcularMediaPorRestaurante(r.getId()));
    }
}
