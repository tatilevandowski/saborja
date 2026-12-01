package br.com.saborja.service;

import br.com.saborja.domain.enums.TipoVeiculo;
import br.com.saborja.domain.exception.ConflitoException;
import br.com.saborja.domain.exception.RecursoNaoEncontradoException;
import br.com.saborja.domain.model.Entregador;
import br.com.saborja.domain.model.Usuario;
import br.com.saborja.dto.EntregadorRequest;
import br.com.saborja.dto.EntregadorResponse;
import br.com.saborja.dto.PedidoResponse;
import br.com.saborja.repository.EntregadorRepository;
import br.com.saborja.repository.PedidoRepository;
import br.com.saborja.repository.UsuarioRepository;
import br.com.saborja.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Cadastro do entregador, disponibilidade e entregas atribuídas (RF12). */
@Service
public class EntregadorService {

    private final EntregadorRepository entregadorRepository;
    private final UsuarioRepository usuarioRepository;
    private final PedidoRepository pedidoRepository;

    public EntregadorService(EntregadorRepository entregadorRepository, UsuarioRepository usuarioRepository,
                             PedidoRepository pedidoRepository) {
        this.entregadorRepository = entregadorRepository;
        this.usuarioRepository = usuarioRepository;
        this.pedidoRepository = pedidoRepository;
    }

    @Transactional
    public EntregadorResponse cadastrar(EntregadorRequest req) {
        Long uid = SecurityUtils.usuarioAtual().id();
        if (entregadorRepository.findByUsuarioId(uid).isPresent()) {
            throw new ConflitoException("Você já possui cadastro de entregador; use PUT /api/v1/entregadores/me.");
        }
        String cpf = Formatos.cpf(req.cpf().trim());
        if (entregadorRepository.findByCpf(cpf).isPresent()) {
            throw new ConflitoException("CPF já cadastrado.");
        }
        Usuario usuario = usuarioRepository.findById(uid)
                .orElseThrow(() -> RecursoNaoEncontradoException.de("Usuário", uid));
        Entregador entregador = new Entregador(cpf, req.veiculo(), placa(req), usuario);
        return DtoMapper.entregador(entregadorRepository.save(entregador));
    }

    @Transactional(readOnly = true)
    public EntregadorResponse meuCadastro() {
        return DtoMapper.entregador(doUsuarioAtual());
    }

    @Transactional
    public EntregadorResponse atualizar(EntregadorRequest req) {
        Entregador entregador = doUsuarioAtual();
        String cpf = Formatos.cpf(req.cpf().trim());
        entregadorRepository.findByCpf(cpf)
                .filter(outro -> !Objects.equals(outro.getId(), entregador.getId()))
                .ifPresent(outro -> {
                    throw new ConflitoException("CPF já cadastrado.");
                });
        entregador.setCpf(cpf);
        entregador.setVeiculo(req.veiculo());
        entregador.setPlaca(placa(req));
        return DtoMapper.entregador(entregador);
    }

    @Transactional
    public EntregadorResponse alterarDisponibilidade(boolean disponivel) {
        Entregador entregador = doUsuarioAtual();
        entregador.alterarDisponibilidade(disponivel);
        return DtoMapper.entregador(entregador);
    }

    @Transactional(readOnly = true)
    public List<EntregadorResponse> disponiveis() {
        return entregadorRepository.findByDisponivelTrue().stream().map(DtoMapper::entregador).toList();
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> minhasEntregas() {
        return pedidoRepository.findByEntregadorIdOrderByDataHoraDesc(doUsuarioAtual().getId()).stream()
                .map(DtoMapper::pedido).toList();
    }

    private Entregador doUsuarioAtual() {
        return entregadorRepository.findByUsuarioId(SecurityUtils.usuarioAtual().id())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Cadastro de entregador não encontrado; faça POST /api/v1/entregadores."));
    }

    private static String placa(EntregadorRequest req) {
        if (req.veiculo() == TipoVeiculo.BICICLETA) {
            return null;
        }
        if (req.placa() == null || req.placa().isBlank()) {
            throw new IllegalArgumentException("Informe a placa do veículo.");
        }
        return req.placa().trim().replace("-", "").toUpperCase(Locale.ROOT);
    }
}
