package br.com.saborja.controller;

import br.com.saborja.dto.DisponibilidadeRequest;
import br.com.saborja.dto.ProdutoRequest;
import br.com.saborja.dto.ProdutoResponse;
import br.com.saborja.service.ProdutoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/restaurantes/{restauranteId}/produtos")
@Tag(name = "Produtos (cardápio)", description = "CRUD do cardápio do restaurante (RF06) e cardápio público (RF07)")
public class ProdutoController {

    private final ProdutoService produtoService;

    public ProdutoController(ProdutoService produtoService) {
        this.produtoService = produtoService;
    }

    @GetMapping
    @Operation(summary = "Cardápio do restaurante",
            description = "Público: apenas produtos disponíveis. Com incluirIndisponiveis=true (responsável logado), lista todos.")
    public List<ProdutoResponse> listar(@PathVariable Long restauranteId,
                                        @Parameter(description = "Somente para o responsável")
                                        @RequestParam(defaultValue = "false") boolean incluirIndisponiveis) {
        return produtoService.listar(restauranteId, incluirIndisponiveis);
    }

    @GetMapping("/{produtoId}")
    @Operation(summary = "Consulta um produto")
    public ProdutoResponse buscar(@PathVariable Long restauranteId, @PathVariable Long produtoId) {
        return produtoService.buscar(restauranteId, produtoId);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('RESTAURANTE','ADMIN')")
    @Operation(summary = "Cadastra um produto no cardápio")
    public ResponseEntity<ProdutoResponse> criar(@PathVariable Long restauranteId,
                                                 @Valid @RequestBody ProdutoRequest req) {
        ProdutoResponse criado = produtoService.criar(restauranteId, req);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                .buildAndExpand(criado.id()).toUri();
        return ResponseEntity.created(location).body(criado);
    }

    @PutMapping("/{produtoId}")
    @PreAuthorize("hasAnyRole('RESTAURANTE','ADMIN')")
    @Operation(summary = "Edita um produto")
    public ProdutoResponse atualizar(@PathVariable Long restauranteId, @PathVariable Long produtoId,
                                     @Valid @RequestBody ProdutoRequest req) {
        return produtoService.atualizar(restauranteId, produtoId, req);
    }

    @PatchMapping("/{produtoId}/disponibilidade")
    @PreAuthorize("hasAnyRole('RESTAURANTE','ADMIN')")
    @Operation(summary = "Marca o produto como disponível ou indisponível")
    public ProdutoResponse alterarDisponibilidade(@PathVariable Long restauranteId, @PathVariable Long produtoId,
                                                  @Valid @RequestBody DisponibilidadeRequest req) {
        return produtoService.alterarDisponibilidade(restauranteId, produtoId, req.disponivel());
    }

    @DeleteMapping("/{produtoId}")
    @PreAuthorize("hasAnyRole('RESTAURANTE','ADMIN')")
    @Operation(summary = "Exclui um produto que ainda não foi pedido")
    public ResponseEntity<Void> remover(@PathVariable Long restauranteId, @PathVariable Long produtoId) {
        produtoService.remover(restauranteId, produtoId);
        return ResponseEntity.noContent().build();
    }
}
