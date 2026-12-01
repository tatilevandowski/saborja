package br.com.saborja.service;

import br.com.saborja.domain.exception.ConflitoException;
import br.com.saborja.domain.exception.RecursoNaoEncontradoException;
import br.com.saborja.domain.model.Categoria;
import br.com.saborja.domain.model.Restaurante;
import br.com.saborja.dto.CategoriaRequest;
import br.com.saborja.dto.CategoriaResponse;
import br.com.saborja.repository.CategoriaRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** CRUD de categorias de culinária (RF05). */
@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;

    public CategoriaService(CategoriaRepository categoriaRepository) {
        this.categoriaRepository = categoriaRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listar() {
        return categoriaRepository.findAll(Sort.by("nome")).stream().map(DtoMapper::categoria).toList();
    }

    @Transactional(readOnly = true)
    public CategoriaResponse buscar(Long id) {
        return DtoMapper.categoria(carregar(id));
    }

    @Transactional
    public CategoriaResponse criar(CategoriaRequest req) {
        String nome = req.nome().trim();
        if (categoriaRepository.existsByNomeIgnoreCase(nome)) {
            throw new ConflitoException("Já existe a categoria " + nome + ".");
        }
        Categoria categoria = new Categoria(nome, Formatos.vazioParaNulo(req.descricao()));
        return DtoMapper.categoria(categoriaRepository.save(categoria));
    }

    @Transactional
    public CategoriaResponse atualizar(Long id, CategoriaRequest req) {
        Categoria categoria = carregar(id);
        String nome = req.nome().trim();
        categoriaRepository.findByNomeIgnoreCase(nome)
                .filter(outra -> !Objects.equals(outra.getId(), id))
                .ifPresent(outra -> {
                    throw new ConflitoException("Já existe a categoria " + nome + ".");
                });
        categoria.setNome(nome);
        categoria.setDescricao(Formatos.vazioParaNulo(req.descricao()));
        return DtoMapper.categoria(categoria);
    }

    /** Remove a categoria e desfaz o vínculo com os restaurantes (tabela de junção). */
    @Transactional
    public void remover(Long id) {
        Categoria categoria = carregar(id);
        for (Restaurante r : new ArrayList<>(categoria.getRestaurantes())) {
            r.removerCategoria(categoria);
        }
        categoriaRepository.delete(categoria);
    }

    public Categoria carregar(Long id) {
        return categoriaRepository.findById(id).orElseThrow(() -> RecursoNaoEncontradoException.de("Categoria", id));
    }
}
