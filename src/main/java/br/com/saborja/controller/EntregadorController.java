package br.com.saborja.controller;

import br.com.saborja.dto.DisponibilidadeRequest;
import br.com.saborja.dto.EntregadorRequest;
import br.com.saborja.dto.EntregadorResponse;
import br.com.saborja.dto.PedidoResponse;
import br.com.saborja.service.EntregadorService;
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
@RequestMapping("/api/v1/entregadores")
@Tag(name = "Entregadores", description = "Cadastro do entregador, disponibilidade e entregas (RF12)")
public class EntregadorController {

    private final EntregadorService entregadorService;

    public EntregadorController(EntregadorService entregadorService) {
        this.entregadorService = entregadorService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ENTREGADOR')")
    @Operation(summary = "Cadastra os dados profissionais do entregador logado")
    public ResponseEntity<EntregadorResponse> cadastrar(@Valid @RequestBody EntregadorRequest req) {
        EntregadorResponse criado = entregadorService.cadastrar(req);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/me").build().toUri();
        return ResponseEntity.created(location).body(criado);
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('ENTREGADOR')")
    @Operation(summary = "Consulta o próprio cadastro de entregador")
    public EntregadorResponse meuCadastro() {
        return entregadorService.meuCadastro();
    }

    @PutMapping("/me")
    @PreAuthorize("hasRole('ENTREGADOR')")
    @Operation(summary = "Edita CPF, veículo e placa")
    public EntregadorResponse atualizar(@Valid @RequestBody EntregadorRequest req) {
        return entregadorService.atualizar(req);
    }

    @PatchMapping("/me/disponibilidade")
    @PreAuthorize("hasRole('ENTREGADOR')")
    @Operation(summary = "Informa se está disponível para entregas")
    public EntregadorResponse alterarDisponibilidade(@Valid @RequestBody DisponibilidadeRequest req) {
        return entregadorService.alterarDisponibilidade(req.disponivel());
    }

    @GetMapping("/me/entregas")
    @PreAuthorize("hasRole('ENTREGADOR')")
    @Operation(summary = "Pedidos atribuídos ao entregador logado")
    public List<PedidoResponse> minhasEntregas() {
        return entregadorService.minhasEntregas();
    }

    @GetMapping("/disponiveis")
    @PreAuthorize("hasAnyRole('RESTAURANTE','ADMIN')")
    @Operation(summary = "Lista entregadores disponíveis para atribuição")
    public List<EntregadorResponse> disponiveis() {
        return entregadorService.disponiveis();
    }
}
