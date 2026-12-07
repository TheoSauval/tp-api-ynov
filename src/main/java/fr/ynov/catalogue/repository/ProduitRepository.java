package fr.ynov.catalogue.repository;

import fr.ynov.catalogue.model.Produit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

public interface ProduitRepository extends JpaRepository<Produit, Long> {

    /** Filtrage fait par la base (et non en Java apres un findAll). Le motif doit deja contenir les '%'. */
    @Query("""
            select p from Produit p
            where (:categorie is null or p.categorie = :categorie)
              and (:motif is null or lower(p.nom) like :motif escape '\\')
            """)
    Page<Produit> rechercher(@Param("categorie") String categorie,
                             @Param("motif") String motif,
                             Pageable pageable);

    boolean existsByReference(String reference);

    boolean existsByReferenceAndIdNot(String reference, Long id);

    /**
     * Decrement atomique : la verification et la mise a jour se font dans une seule requete,
     * donc deux appels simultanes ne peuvent pas faire passer le stock sous zero.
     *
     * @return 1 si le stock a ete decremente, 0 si le produit n'existe pas ou si le stock est insuffisant
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Produit p
            set p.stock = p.stock - :quantite, p.version = p.version + 1
            where p.id = :id and p.stock >= :quantite
            """)
    int decrementerStock(@Param("id") Long id, @Param("quantite") int quantite);

    @Query("select coalesce(sum(p.prixAchat * p.stock), 0) from Produit p")
    BigDecimal valeurStockAuPrixAchat();
}
