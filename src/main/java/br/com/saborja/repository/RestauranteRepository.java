package br.com.saborja.repository;

import br.com.saborja.domain.model.Restaurante;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RestauranteRepository extends JpaRepository<Restaurante, Long> {

    Optional<Restaurante> findByCnpj(String cnpj);

    boolean existsByCnpj(String cnpj);

    /** RF07 — restaurantes abertos, paginados. */
    Page<Restaurante> findByAbertoTrue(Pageable pageable);

    /** RF07 — busca por nome. */
    Page<Restaurante> findByNomeFantasiaContainingIgnoreCase(String nome, Pageable pageable);

    /** RF07 — filtro por categoria (navega pela associação N:M). */
    Page<Restaurante> findByAbertoTrueAndCategorias_NomeIgnoreCase(String categoria, Pageable pageable);

    List<Restaurante> findByResponsavelId(Long responsavelId);

    /**
     * RF07 — busca combinada: nome (parcial, sem diferenciar maiúsculas), categoria (0 = todas)
     * e apenas abertos. Usada pela listagem pública paginada.
     */
    @Query(value = """
            select distinct r from Restaurante r left join r.categorias c
             where (:apenasAbertos = false or r.aberto = true)
               and lower(r.nomeFantasia) like lower(concat('%', :nome, '%'))
               and (:categoriaId = 0 or c.id = :categoriaId)
            """,
            countQuery = """
            select count(distinct r) from Restaurante r left join r.categorias c
             where (:apenasAbertos = false or r.aberto = true)
               and lower(r.nomeFantasia) like lower(concat('%', :nome, '%'))
               and (:categoriaId = 0 or c.id = :categoriaId)
            """)
    Page<Restaurante> buscar(@Param("nome") String nome, @Param("categoriaId") Long categoriaId,
                             @Param("apenasAbertos") boolean apenasAbertos, Pageable pageable);
}
