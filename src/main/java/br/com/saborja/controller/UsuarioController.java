package br.com.saborja.controller;

import br.com.saborja.dto.UsuarioResponse;
import br.com.saborja.dto.UsuarioUpdateRequest;
import br.com.saborja.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/usuarios")
@Tag(name = "Usuários", description = "Perfil do usuário logado (RF02)")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/me")
    @Operation(summary = "Consulta o próprio perfil")
    public UsuarioResponse me() {
        return usuarioService.buscarAtual();
    }

    @PutMapping("/me")
    @Operation(summary = "Edita o próprio perfil (nome, telefone e, opcionalmente, a senha)")
    public UsuarioResponse atualizarMe(@Valid @RequestBody UsuarioUpdateRequest req) {
        return usuarioService.atualizarAtual(req);
    }
}
