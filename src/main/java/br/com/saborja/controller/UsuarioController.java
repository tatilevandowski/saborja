package br.com.saborja.controller;

import br.com.saborja.dto.AtivacaoRequest;
import br.com.saborja.dto.PageResponse;
import br.com.saborja.dto.UsuarioResponse;
import br.com.saborja.dto.UsuarioUpdateRequest;
import br.com.saborja.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/usuarios")
@Tag(name = "Usuários", description = "Perfil do usuário logado e administração de contas (RF02)")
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

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Lista usuários (ADMIN)")
    public PageResponse<UsuarioResponse> listar(@ParameterObject @PageableDefault(size = 20, sort = "nome") Pageable pageable) {
        return usuarioService.listar(pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Consulta um usuário (ADMIN)")
    public UsuarioResponse buscar(@PathVariable Long id) {
        return usuarioService.buscar(id);
    }

    @PatchMapping("/{id}/ativacao")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Ativa ou desativa uma conta (ADMIN)")
    public UsuarioResponse alterarAtivacao(@PathVariable Long id, @Valid @RequestBody AtivacaoRequest req) {
        return usuarioService.alterarAtivacao(id, req.ativo());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Exclusão lógica: desativa a conta (ADMIN)")
    public ResponseEntity<Void> desativar(@PathVariable Long id) {
        usuarioService.alterarAtivacao(id, false);
        return ResponseEntity.noContent().build();
    }
}
