package fr.ynov.catalogue.config;

import fr.ynov.catalogue.model.Produit;
import fr.ynov.catalogue.repository.ProduitRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/** Jeu de donnees de demonstration, hors tests (profil "test"). */
@Component
@Profile("!test")
public class DonneesDeDepart implements CommandLineRunner {

    private final ProduitRepository repository;

    public DonneesDeDepart(ProduitRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        repository.saveAll(List.of(
                new Produit("Clavier mecanique", "CLAVIER-01", new BigDecimal("49.90"), new BigDecimal("21.50"), 50, "peripheriques", false),
                new Produit("Souris sans fil", "SOURIS-02", new BigDecimal("19.90"), new BigDecimal("7.80"), 200, "peripheriques", false),
                new Produit("Ecran 27 pouces", "ECRAN-03", new BigDecimal("189.00"), new BigDecimal("120.00"), 12, "ecrans", false),
                new Produit("Ecran 34 pouces incurve", "ECRAN-04", new BigDecimal("399.00"), new BigDecimal("260.00"), 4, "ecrans", false),
                new Produit("Casque audio", "CASQUE-05", new BigDecimal("59.00"), new BigDecimal("24.00"), 30, "audio", true)
        ));
    }
}
