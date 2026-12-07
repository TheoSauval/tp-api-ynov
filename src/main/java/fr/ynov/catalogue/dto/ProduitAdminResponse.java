package fr.ynov.catalogue.dto;

import fr.ynov.catalogue.model.Produit;
import fr.ynov.catalogue.model.StatutProduit;

import java.math.BigDecimal;
import java.time.Instant;

/** Vue complete d'un produit, reservee a l'administrateur (inclut le prix d'achat et la version). */
public record ProduitAdminResponse(
        Long id,
        String nom,
        String reference,
        BigDecimal prixUnitaire,
        BigDecimal prixAchat,
        int stock,
        String categorie,
        boolean retire,
        StatutProduit statut,
        Instant dateCreation,
        long version
) {
    public static ProduitAdminResponse depuis(Produit p) {
        return new ProduitAdminResponse(p.getId(), p.getNom(), p.getReference(), p.getPrixUnitaire(),
                p.getPrixAchat(), p.getStock(), p.getCategorie(), p.isRetire(), p.getStatut(),
                p.getDateCreation(), p.getVersion());
    }
}
