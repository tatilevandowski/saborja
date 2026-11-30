package br.com.saborja.service;

import br.com.saborja.domain.exception.RecursoNaoEncontradoException;
import br.com.saborja.domain.model.Endereco;
import br.com.saborja.domain.model.Usuario;
import br.com.saborja.dto.EnderecoRequest;
import br.com.saborja.dto.EnderecoResponse;
import br.com.saborja.repository.EnderecoRepository;
import br.com.saborja.repository.PedidoRepository;
import br.com.saborja.repository.UsuarioRepository;
import br.com.saborja.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** CRUD dos endereços do usuário autenticado (RF03). Cada usuário só vê os próprios endereços (RNF09). */
@Service
public class EnderecoService {

    private final EnderecoRepository enderecoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PedidoRepository pedidoRepository;

    public EnderecoService(EnderecoRepository enderecoRepository, UsuarioRepository usuarioRepository,
                           PedidoRepository pedidoRepository) {
        this.enderecoRepository = enderecoRepository;
        this.usuarioRepository = usuarioRepository;
        this.pedidoRepository = pedidoRepository;
    }

    @Transactional(readOnly = true)
    public List<EnderecoResponse> listar() {
        return doUsuario().stream()
                .sorted(Comparator.comparing((Endereco e) -> !Boolean.TRUE.equals(e.getPrincipal()))
                        .thenComparing(Endereco::getId))
                .map(DtoMapper::endereco)
                .toList();
    }

    @Transactional(readOnly = true)
    public EnderecoResponse buscar(Long id) {
        return DtoMapper.endereco(carregarDoUsuario(id));
    }

    @Transactional
    public EnderecoResponse criar(EnderecoRequest req) {
        Long uid = SecurityUtils.usuarioAtual().id();
        Usuario usuario = usuarioRepository.findById(uid)
                .orElseThrow(() -> RecursoNaoEncontradoException.de("Usuário", uid));
        boolean primeiro = enderecoRepository.findByUsuarioId(uid).isEmpty();
        Endereco endereco = new Endereco();
        preencher(endereco, req);
        endereco.setUsuario(usuario);
        endereco = enderecoRepository.save(endereco);
        if (primeiro || Boolean.TRUE.equals(req.principal())) {
            marcarPrincipal(endereco);
        }
        return DtoMapper.endereco(endereco);
    }

    @Transactional
    public EnderecoResponse atualizar(Long id, EnderecoRequest req) {
        Endereco endereco = carregarDoUsuario(id);
        preencher(endereco, req);
        if (Boolean.TRUE.equals(req.principal())) {
            marcarPrincipal(endereco);
        }
        return DtoMapper.endereco(endereco);
    }

    @Transactional
    public EnderecoResponse definirPrincipal(Long id) {
        Endereco endereco = carregarDoUsuario(id);
        marcarPrincipal(endereco);
        return DtoMapper.endereco(endereco);
    }

    /**
     * Remove o endereço. Se ele já foi usado em pedidos, apenas o desvincula do usuário,
     * preservando o histórico de entregas.
     */
    @Transactional
    public void remover(Long id) {
        Endereco endereco = carregarDoUsuario(id);
        Long uid = endereco.getUsuario().getId();
        boolean eraPrincipal = Boolean.TRUE.equals(endereco.getPrincipal());
        if (pedidoRepository.existsByEnderecoEntregaId(id)) {
            endereco.setUsuario(null);
            endereco.setPrincipal(false);
        } else {
            enderecoRepository.delete(endereco);
        }
        enderecoRepository.flush();
        if (eraPrincipal) {
            enderecoRepository.findByUsuarioId(uid).stream()
                    .min(Comparator.comparing(Endereco::getId))
                    .ifPresent(e -> e.setPrincipal(true));
        }
    }

    private void marcarPrincipal(Endereco escolhido) {
        for (Endereco e : enderecoRepository.findByUsuarioId(escolhido.getUsuario().getId())) {
            e.setPrincipal(Objects.equals(e.getId(), escolhido.getId()));
        }
        escolhido.setPrincipal(true);
    }

    private List<Endereco> doUsuario() {
        return enderecoRepository.findByUsuarioId(SecurityUtils.usuarioAtual().id());
    }

    private Endereco carregarDoUsuario(Long id) {
        Long uid = SecurityUtils.usuarioAtual().id();
        return enderecoRepository.findById(id)
                .filter(e -> e.getUsuario() != null && Objects.equals(e.getUsuario().getId(), uid))
                .orElseThrow(() -> RecursoNaoEncontradoException.de("Endereço", id));
    }

    static void preencher(Endereco e, EnderecoRequest req) {
        e.setLogradouro(req.logradouro().trim());
        e.setNumero(req.numero().trim());
        e.setComplemento(Formatos.vazioParaNulo(req.complemento()));
        e.setBairro(req.bairro().trim());
        e.setCidade(req.cidade().trim());
        e.setUf(req.uf().trim().toUpperCase(Locale.ROOT));
        e.setCep(Formatos.cep(req.cep().trim()));
    }
}
