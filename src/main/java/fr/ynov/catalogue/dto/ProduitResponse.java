package fr.ynov.catalogue.dto;

import fr.ynov.catalogue.model.Produit;
import fr.ynov.catalogue.model.StatutProduit;

import java.math.BigDecimal;
import java.time.Instant;

/** Vue publique d'un produit : le prix d'achat (donnee commerciale sensible) n'est pas expose. */
public record ProduitResponse(
        Long id,
        String nom,
        String reference,
        BigDecimal prixUnitaire,
        int stock,
        String categorie,
        StatutProduit statut,
        Instant dateCreation
) {
    public static ProduitResponse depuis(Produit p) {
        return new ProduitResponse(p.getId(), p.getNom(), p.getReference(), p.getPrixUnitaire(),
                p.getStock(), p.getCategorie(), p.getStatut(), p.getDateCreation());
    }
}
