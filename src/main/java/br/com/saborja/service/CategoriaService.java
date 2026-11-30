package br.com.saborja.service;

import br.com.saborja.domain.exception.RecursoNaoEncontradoException;
import br.com.saborja.domain.model.Categoria;
import br.com.saborja.dto.CategoriaResponse;
import br.com.saborja.repository.CategoriaRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Consulta de categorias de culinária (RF05).
 * TODO (issue "Administração"): criar, editar e remover categorias (ADMIN).
 */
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

    public Categoria carregar(Long id) {
        return categoriaRepository.findById(id).orElseThrow(() -> RecursoNaoEncontradoException.de("Categoria", id));
    }
}
