package br.com.saborja.controller;

import br.com.saborja.dto.EnderecoRequest;
import br.com.saborja.dto.EnderecoResponse;
import br.com.saborja.service.EnderecoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/enderecos")
@PreAuthorize("hasRole('CLIENTE')")
@Tag(name = "Endereços", description = "CRUD dos endereços de entrega do cliente logado (RF03)")
public class EnderecoController {

    private final EnderecoService enderecoService;

    public EnderecoController(EnderecoService enderecoService) {
        this.enderecoService = enderecoService;
    }

    @GetMapping
    @Operation(summary = "Lista os endereços do cliente (principal primeiro)")
    public List<EnderecoResponse> listar() {
        return enderecoService.listar();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta um endereço do cliente")
    public EnderecoResponse buscar(@PathVariable Long id) {
        return enderecoService.buscar(id);
    }

    @PostMapping
    @Operation(summary = "Cadastra um endereço (o primeiro vira principal)")
    public ResponseEntity<EnderecoResponse> criar(@Valid @RequestBody EnderecoRequest req) {
        EnderecoResponse criado = enderecoService.criar(req);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                .buildAndExpand(criado.id()).toUri();
        return ResponseEntity.created(location).body(criado);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Edita um endereço")
    public EnderecoResponse atualizar(@PathVariable Long id, @Valid @RequestBody EnderecoRequest req) {
        return enderecoService.atualizar(id, req);
    }

    @PatchMapping("/{id}/principal")
    @Operation(summary = "Define o endereço como principal")
    public EnderecoResponse definirPrincipal(@PathVariable Long id) {
        return enderecoService.definirPrincipal(id);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Remove um endereço (se já usado em pedidos, apenas o desvincula)")
    public ResponseEntity<Void> remover(@PathVariable Long id) {
        enderecoService.remover(id);
        return ResponseEntity.noContent().build();
    }
}
