package br.com.saborja.service;

import br.com.saborja.domain.model.*;
import br.com.saborja.dto.*;

import java.util.Comparator;
import java.util.List;

/**
 * Converte entidades em DTOs (RNF04). Deve ser chamado dentro de uma transação,
 * pois navega por associações LAZY.
 */
public final class DtoMapper {

    private DtoMapper() {
    }

    public static UsuarioResponse usuario(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getNome(), u.getEmail(), u.getTelefone(), u.getPerfil(),
                u.getAtivo(), u.getCriadoEm());
    }

    public static EnderecoResponse endereco(Endereco e) {
        return new EnderecoResponse(e.getId(), e.getLogradouro(), e.getNumero(), e.getComplemento(), e.getBairro(),
                e.getCidade(), e.getUf(), e.getCep(), e.getPrincipal(), e.formatar());
    }

    public static CategoriaResponse categoria(Categoria c) {
        return new CategoriaResponse(c.getId(), c.getNome(), c.getDescricao());
    }

    public static ProdutoResponse produto(Produto p) {
        return new ProdutoResponse(p.getId(), p.getNome(), p.getDescricao(), p.getPreco(), p.getDisponivel(),
                p.getImagemUrl(), p.getRestaurante().getId());
    }

    public static RestauranteResponse restaurante(Restaurante r, Double notaMedia) {
        List<CategoriaResponse> categorias = r.getCategorias().stream()
                .sorted(Comparator.comparing(Categoria::getNome))
                .map(DtoMapper::categoria)
                .toList();
        Double media = notaMedia == null ? null : Math.round(notaMedia * 10) / 10.0;
        return new RestauranteResponse(r.getId(), r.getNomeFantasia(), r.getCnpj(), r.getTelefone(),
                r.getTaxaEntrega(), r.getTempoMedioPreparoMin(), r.getAberto(), endereco(r.getEndereco()),
                categorias, media, r.getResponsavel().getId());
    }

    public static AvaliacaoResponse avaliacao(Avaliacao a) {
        return new AvaliacaoResponse(a.getId(), a.getPedido().getId(), a.getNota(), a.getComentario(),
                a.getDataAvaliacao(), a.getPedido().getCliente().getNome());
    }

    public static EntregadorResponse entregador(Entregador e) {
        Usuario u = e.getUsuario();
        return new EntregadorResponse(e.getId(), e.getCpf(), e.getVeiculo(), e.getPlaca(), e.getDisponivel(),
                u.getId(), u.getNome(), u.getTelefone());
    }

    public static PedidoResponse pedido(Pedido p) {
        List<ItemPedidoResponse> itens = p.getItens().stream()
                .map(i -> new ItemPedidoResponse(i.getId(), i.getProduto().getId(), i.getProduto().getNome(),
                        i.getQuantidade(), i.getPrecoUnitario(), i.calcularSubtotal(), i.getObservacao()))
                .toList();
        Pagamento pg = p.getPagamento();
        PagamentoResponse pagamento = pg == null ? null : new PagamentoResponse(pg.getId(), pg.getForma(),
                pg.getStatus(), pg.getValor(), pg.getDataPagamento(), pg.getCodigoTransacao());
        Entregador ent = p.getEntregador();
        return new PedidoResponse(p.getId(), p.getDataHora(), p.getStatus(), p.getSubtotal(), p.getTaxaEntrega(),
                p.getValorTotal(), p.getObservacao(),
                p.getCliente().getId(), p.getCliente().getNome(),
                p.getRestaurante().getId(), p.getRestaurante().getNomeFantasia(),
                p.getEnderecoEntrega().formatar(),
                ent == null ? null : ent.getId(), ent == null ? null : ent.getUsuario().getNome(),
                itens, pagamento, p.getAvaliacao() == null ? null : avaliacao(p.getAvaliacao()));
    }
}
