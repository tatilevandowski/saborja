package br.com.saborja.controller;

import br.com.saborja.domain.enums.StatusPedido;
import br.com.saborja.dto.*;
import br.com.saborja.service.RestauranteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/restaurantes")
@Tag(name = "Restaurantes", description = "Cadastro, busca, abertura e pedidos recebidos (RF04, RF07, RF14)")
public class RestauranteController {

    private final RestauranteService restauranteService;

    public RestauranteController(RestauranteService restauranteService) {
        this.restauranteService = restauranteService;
    }

    @GetMapping
    @SecurityRequirements
    @Operation(summary = "Busca restaurantes (público, paginado; padrão 20 por página)")
    public PageResponse<RestauranteResponse> listar(
            @Parameter(description = "Parte do nome fantasia") @RequestParam(required = false) String nome,
            @Parameter(description = "Id da categoria") @RequestParam(required = false) Long categoriaId,
            @Parameter(description = "Somente restaurantes abertos") @RequestParam(defaultValue = "true") boolean apenasAbertos,
            @ParameterObject @PageableDefault(size = 20, sort = "nomeFantasia") Pageable pageable) {
        return restauranteService.listar(nome, categoriaId, apenasAbertos, pageable);
    }

    @GetMapping("/{id}")
    @SecurityRequirements
    @Operation(summary = "Consulta um restaurante (público)")
    public RestauranteResponse buscar(@PathVariable Long id) {
        return restauranteService.buscar(id);
    }

    @GetMapping("/meus")
    @PreAuthorize("hasRole('RESTAURANTE')")
    @Operation(summary = "Lista os restaurantes do responsável logado")
    public List<RestauranteResponse> meus() {
        return restauranteService.meus();
    }

    @PostMapping
    @PreAuthorize("hasRole('RESTAURANTE')")
    @Operation(summary = "Cadastra um restaurante (criado fechado)")
    public ResponseEntity<RestauranteResponse> criar(@Valid @RequestBody RestauranteRequest req) {
        RestauranteResponse criado = restauranteService.criar(req);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                .buildAndExpand(criado.id()).toUri();
        return ResponseEntity.created(location).body(criado);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('RESTAURANTE','ADMIN')")
    @Operation(summary = "Edita um restaurante (responsável ou ADMIN)")
    public RestauranteResponse atualizar(@PathVariable Long id, @Valid @RequestBody RestauranteRequest req) {
        return restauranteService.atualizar(id, req);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('RESTAURANTE','ADMIN')")
    @Operation(summary = "Exclui um restaurante sem pedidos, com seu cardápio (responsável ou ADMIN)")
    public ResponseEntity<Void> remover(@PathVariable Long id) {
        restauranteService.remover(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/abertura")
    @PreAuthorize("hasAnyRole('RESTAURANTE','ADMIN')")
    @Operation(summary = "Abre ou fecha o restaurante para pedidos")
    public RestauranteResponse alterarAbertura(@PathVariable Long id, @Valid @RequestBody AberturaRequest req) {
        return restauranteService.alterarAbertura(id, req.aberto());
    }

    @GetMapping("/{id}/avaliacoes")
    @SecurityRequirements
    @Operation(summary = "Lista as avaliações do restaurante (público)")
    public List<AvaliacaoResponse> avaliacoes(@PathVariable Long id) {
        return restauranteService.avaliacoes(id);
    }

    @GetMapping("/{id}/pedidos")
    @PreAuthorize("hasAnyRole('RESTAURANTE','ADMIN')")
    @Operation(summary = "Pedidos recebidos, com filtro por status e período (RF14)")
    public List<PedidoResponse> pedidos(@PathVariable Long id,
                                        @RequestParam(required = false) StatusPedido status,
                                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
                                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return restauranteService.pedidos(id, status, inicio, fim);
    }

    @GetMapping("/{id}/relatorio-vendas")
    @PreAuthorize("hasAnyRole('RESTAURANTE','ADMIN')")
    @Operation(summary = "Relatório de vendas dos pedidos entregues no período (RF15)")
    public RelatorioVendasResponse relatorioVendas(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return restauranteService.relatorioVendas(id, inicio, fim);
    }
}
