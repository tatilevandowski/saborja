package br.com.saborja.service;

import br.com.saborja.domain.enums.FormaPagamento;
import br.com.saborja.domain.enums.StatusPagamento;
import br.com.saborja.domain.enums.StatusPedido;
import br.com.saborja.domain.exception.ConflitoException;
import br.com.saborja.domain.exception.RecursoNaoEncontradoException;
import br.com.saborja.domain.exception.RegraNegocioException;
import br.com.saborja.domain.model.*;
import br.com.saborja.dto.*;
import br.com.saborja.repository.*;
import br.com.saborja.security.SecurityUtils;
import br.com.saborja.security.UsuarioAutenticado;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Ciclo de vida do pedido: criação (RF08), status (RF09), cancelamento (RF10), pagamento (RF11),
 * atribuição de entregador (RF12), avaliação (RF13) e histórico do cliente (RF14).
 * Operações que alteram várias entidades rodam em uma única transação (RNF07).
 */
@Service
public class PedidoService {

    private static final Set<StatusPedido> STATUS_RESTAURANTE =
            EnumSet.of(StatusPedido.CONFIRMADO, StatusPedido.EM_PREPARO, StatusPedido.SAIU_PARA_ENTREGA);
    private static final Set<StatusPedido> STATUS_ENTREGADOR =
            EnumSet.of(StatusPedido.SAIU_PARA_ENTREGA, StatusPedido.ENTREGUE);

    private final PedidoRepository pedidoRepository;
    private final UsuarioRepository usuarioRepository;
    private final RestauranteRepository restauranteRepository;
    private final EnderecoRepository enderecoRepository;
    private final ProdutoRepository produtoRepository;
    private final EntregadorRepository entregadorRepository;
    private final AvaliacaoRepository avaliacaoRepository;

    public PedidoService(PedidoRepository pedidoRepository, UsuarioRepository usuarioRepository,
                         RestauranteRepository restauranteRepository, EnderecoRepository enderecoRepository,
                         ProdutoRepository produtoRepository, EntregadorRepository entregadorRepository,
                         AvaliacaoRepository avaliacaoRepository) {
        this.pedidoRepository = pedidoRepository;
        this.usuarioRepository = usuarioRepository;
        this.restauranteRepository = restauranteRepository;
        this.enderecoRepository = enderecoRepository;
        this.produtoRepository = produtoRepository;
        this.entregadorRepository = entregadorRepository;
        this.avaliacaoRepository = avaliacaoRepository;
    }

    /** Cria o pedido com itens e pagamento PENDENTE em uma única transação. */
    @Transactional
    public PedidoResponse criar(PedidoRequest req) {
        Long uid = SecurityUtils.usuarioAtual().id();
        Usuario cliente = usuarioRepository.findById(uid)
                .orElseThrow(() -> RecursoNaoEncontradoException.de("Usuário", uid));
        Restaurante restaurante = restauranteRepository.findById(req.restauranteId())
                .orElseThrow(() -> RecursoNaoEncontradoException.de("Restaurante", req.restauranteId()));
        Endereco endereco = enderecoRepository.findById(req.enderecoEntregaId())
                .filter(e -> e.getUsuario() != null && Objects.equals(e.getUsuario().getId(), uid))
                .orElseThrow(() -> RecursoNaoEncontradoException.de("Endereço", req.enderecoEntregaId()));

        Pedido pedido = new Pedido(cliente, restaurante, endereco, Formatos.vazioParaNulo(req.observacao()));
        for (ItemPedidoRequest item : req.itens()) {
            Produto produto = produtoRepository.findById(item.produtoId())
                    .orElseThrow(() -> RecursoNaoEncontradoException.de("Produto", item.produtoId()));
            pedido.adicionarItem(produto, item.quantidade(), Formatos.vazioParaNulo(item.observacao()));
        }
        pedido.definirPagamento(new Pagamento(req.formaPagamento(), pedido.getValorTotal()));
        return DtoMapper.pedido(pedidoRepository.save(pedido));
    }

    @Transactional(readOnly = true)
    public PageResponse<PedidoResponse> meusPedidos(Pageable pageable) {
        Long uid = SecurityUtils.usuarioAtual().id();
        return PageResponse.de(pedidoRepository.findByClienteIdOrderByDataHoraDesc(uid, pageable)
                .map(DtoMapper::pedido));
    }

    @Transactional(readOnly = true)
    public PedidoResponse buscar(Long id) {
        Pedido pedido = carregar(id);
        UsuarioAutenticado u = SecurityUtils.usuarioAtual();
        boolean podeVer = u.isAdmin() || Permissoes.ehCliente(pedido, u)
                || Permissoes.ehResponsavel(pedido.getRestaurante(), u) || Permissoes.ehEntregador(pedido, u);
        if (!podeVer) {
            throw new AccessDeniedException("Você não tem acesso a este pedido.");
        }
        return DtoMapper.pedido(pedido);
    }

    /**
     * Avança o status (RF09). O restaurante confirma, prepara e envia; o entregador atribuído
     * pode enviar e concluir a entrega. A confirmação exige pagamento aprovado, exceto em DINHEIRO (RF11).
     */
    @Transactional
    public PedidoResponse atualizarStatus(Long id, StatusPedido novo) {
        if (novo == StatusPedido.CANCELADO) {
            return cancelar(id);
        }
        Pedido pedido = carregar(id);
        UsuarioAutenticado u = SecurityUtils.usuarioAtual();
        boolean permitido = u.isAdmin()
                || (Permissoes.ehResponsavel(pedido.getRestaurante(), u) && STATUS_RESTAURANTE.contains(novo))
                || (Permissoes.ehEntregador(pedido, u) && STATUS_ENTREGADOR.contains(novo));
        if (!permitido) {
            throw new AccessDeniedException("Você não pode mudar este pedido para " + novo + ".");
        }
        Pagamento pagamento = pedido.getPagamento();
        if (novo == StatusPedido.CONFIRMADO && pagamento.getForma() != FormaPagamento.DINHEIRO
                && pagamento.getStatus() != StatusPagamento.APROVADO) {
            throw new RegraNegocioException("O pedido só pode ser confirmado após o pagamento aprovado.");
        }
        pedido.atualizarStatus(novo);
        if (novo == StatusPedido.ENTREGUE && pagamento.getForma() == FormaPagamento.DINHEIRO
                && pagamento.getStatus() == StatusPagamento.PENDENTE) {
            pagamento.aprovar("DINHEIRO-ENTREGA-" + pedido.getId()); // recebido na entrega
        }
        return DtoMapper.pedido(pedido);
    }

    /** Cancela até EM_PREPARO e estorna pagamento aprovado (RF10). */
    @Transactional
    public PedidoResponse cancelar(Long id) {
        Pedido pedido = carregar(id);
        UsuarioAutenticado u = SecurityUtils.usuarioAtual();
        if (!u.isAdmin() && !Permissoes.ehCliente(pedido, u) && !Permissoes.ehResponsavel(pedido.getRestaurante(), u)) {
            throw new AccessDeniedException("Só o cliente ou o restaurante podem cancelar o pedido.");
        }
        pedido.cancelar();
        return DtoMapper.pedido(pedido);
    }

    /** Registra o retorno do meio de pagamento (simulado): APROVADO ou RECUSADO (RF11). */
    @Transactional
    public PedidoResponse registrarPagamento(Long id, PagamentoStatusRequest req) {
        Pedido pedido = carregar(id);
        UsuarioAutenticado u = SecurityUtils.usuarioAtual();
        if (!u.isAdmin() && !Permissoes.ehCliente(pedido, u) && !Permissoes.ehResponsavel(pedido.getRestaurante(), u)) {
            throw new AccessDeniedException("Você não pode registrar o pagamento deste pedido.");
        }
        if (pedido.getStatus() == StatusPedido.CANCELADO) {
            throw new RegraNegocioException("O pedido está cancelado.");
        }
        Pagamento pagamento = pedido.getPagamento();
        switch (req.status()) {
            case APROVADO -> pagamento.aprovar(req.codigoTransacao() == null || req.codigoTransacao().isBlank()
                    ? pagamento.getForma().name() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase()
                    : req.codigoTransacao().trim());
            case RECUSADO -> pagamento.recusar();
            default -> throw new IllegalArgumentException("Informe APROVADO ou RECUSADO.");
        }
        return DtoMapper.pedido(pedido);
    }

    /** O restaurante atribui um entregador disponível a um pedido EM_PREPARO (RF12). */
    @Transactional
    public PedidoResponse atribuirEntregador(Long id, Long entregadorId) {
        Pedido pedido = carregar(id);
        Permissoes.exigirResponsavel(pedido.getRestaurante());
        Entregador entregador = entregadorRepository.findById(entregadorId)
                .orElseThrow(() -> RecursoNaoEncontradoException.de("Entregador", entregadorId));
        pedido.atribuirEntregador(entregador);
        return DtoMapper.pedido(pedido);
    }

    /** Avaliação única por pedido entregue, nota 1 a 5 (RF13). */
    @Transactional
    public AvaliacaoResponse avaliar(Long id, AvaliacaoRequest req) {
        Pedido pedido = carregar(id);
        if (!Permissoes.ehCliente(pedido, SecurityUtils.usuarioAtual())) {
            throw new AccessDeniedException("Só o cliente que fez o pedido pode avaliá-lo.");
        }
        if (avaliacaoRepository.existsByPedidoId(id)) {
            throw new ConflitoException("Este pedido já foi avaliado.");
        }
        Avaliacao avaliacao = new Avaliacao(pedido, req.nota(), Formatos.vazioParaNulo(req.comentario()));
        return DtoMapper.avaliacao(avaliacaoRepository.save(avaliacao));
    }

    private Pedido carregar(Long id) {
        return pedidoRepository.findById(id).orElseThrow(() -> RecursoNaoEncontradoException.de("Pedido", id));
    }
}
