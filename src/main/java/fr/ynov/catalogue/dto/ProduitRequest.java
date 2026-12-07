package fr.ynov.catalogue.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Donnees envoyees par le client pour creer ou remplacer un produit (sans id ni date). */
public record ProduitRequest(
        @NotBlank @Size(max = 100) String nom,
        @NotBlank @Size(max = 50) @Pattern(regexp = "[A-Z0-9-]+", message = "majuscules, chiffres et tirets uniquement")
        String reference,
        @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal prixUnitaire,
        @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal prixAchat,
        @NotNull @PositiveOrZero Integer stock,
        @NotBlank @Size(max = 50) String categorie,
        Boolean retire
) {
    /** Nettoie les espaces avant la validation (" ecrans " devient "ecrans"). */
    public ProduitRequest {
        nom = nettoyer(nom);
        reference = nettoyer(reference);
        categorie = nettoyer(categorie);
    }

    private static String nettoyer(String s) {
        return s == null ? null : s.strip();
    }

    public boolean estRetire() {
        return Boolean.TRUE.equals(retire);
    }
}
