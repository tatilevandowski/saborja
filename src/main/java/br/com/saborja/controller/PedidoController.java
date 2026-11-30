package br.com.saborja.controller;

import br.com.saborja.dto.*;
import br.com.saborja.service.PedidoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/pedidos")
@Tag(name = "Pedidos", description = "Criação, status, cancelamento, pagamento, entrega e avaliação (RF08 a RF14)")
public class PedidoController {

    private final PedidoService pedidoService;

    public PedidoController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @PostMapping
    @PreAuthorize("hasRole('CLIENTE')")
    @Operation(summary = "Cria um pedido com itens e pagamento PENDENTE")
    public ResponseEntity<PedidoResponse> criar(@Valid @RequestBody PedidoRequest req) {
        PedidoResponse criado = pedidoService.criar(req);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                .buildAndExpand(criado.id()).toUri();
        return ResponseEntity.created(location).body(criado);
    }

    @GetMapping
    @PreAuthorize("hasRole('CLIENTE')")
    @Operation(summary = "Histórico de pedidos do cliente, do mais recente ao mais antigo")
    public PageResponse<PedidoResponse> meusPedidos(@ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        return pedidoService.meusPedidos(pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta um pedido (cliente, restaurante, entregador atribuído ou ADMIN)")
    public PedidoResponse buscar(@PathVariable Long id) {
        return pedidoService.buscar(id);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Avança o status: CRIADO → CONFIRMADO → EM_PREPARO → SAIU_PARA_ENTREGA → ENTREGUE")
    public PedidoResponse atualizarStatus(@PathVariable Long id, @Valid @RequestBody StatusPedidoRequest req) {
        return pedidoService.atualizarStatus(id, req.status());
    }

    @PostMapping("/{id}/cancelamento")
    @PreAuthorize("hasAnyRole('CLIENTE','RESTAURANTE','ADMIN')")
    @Operation(summary = "Cancela o pedido até EM_PREPARO; pagamento aprovado é estornado")
    public PedidoResponse cancelar(@PathVariable Long id) {
        return pedidoService.cancelar(id);
    }

    @PatchMapping("/{id}/pagamento")
    @PreAuthorize("hasAnyRole('CLIENTE','RESTAURANTE','ADMIN')")
    @Operation(summary = "Registra o retorno do meio de pagamento (simulado): APROVADO ou RECUSADO")
    public PedidoResponse registrarPagamento(@PathVariable Long id, @Valid @RequestBody PagamentoStatusRequest req) {
        return pedidoService.registrarPagamento(id, req);
    }

    @PatchMapping("/{id}/entregador")
    @PreAuthorize("hasAnyRole('RESTAURANTE','ADMIN')")
    @Operation(summary = "Atribui um entregador disponível a um pedido EM_PREPARO")
    public PedidoResponse atribuirEntregador(@PathVariable Long id, @Valid @RequestBody AtribuirEntregadorRequest req) {
        return pedidoService.atribuirEntregador(id, req.entregadorId());
    }

    @PostMapping("/{id}/avaliacao")
    @PreAuthorize("hasRole('CLIENTE')")
    @Operation(summary = "Avalia um pedido entregue (nota 1 a 5, uma vez por pedido)")
    public ResponseEntity<AvaliacaoResponse> avaliar(@PathVariable Long id, @Valid @RequestBody AvaliacaoRequest req) {
        AvaliacaoResponse criada = pedidoService.avaliar(id, req);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().build().toUri();
        return ResponseEntity.created(location).body(criada);
    }
}
