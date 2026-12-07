package fr.ynov.catalogue.service;

import fr.ynov.catalogue.dto.ProduitAdminResponse;
import fr.ynov.catalogue.dto.ProduitRequest;
import fr.ynov.catalogue.dto.ProduitResponse;
import fr.ynov.catalogue.dto.StatistiquesResponse;
import fr.ynov.catalogue.exception.ProduitIntrouvableException;
import fr.ynov.catalogue.exception.ReferenceDejaUtiliseeException;
import fr.ynov.catalogue.exception.StockInsuffisantException;
import fr.ynov.catalogue.exception.TriInvalideException;
import fr.ynov.catalogue.exception.VersionPerimeeException;
import fr.ynov.catalogue.model.Produit;
import fr.ynov.catalogue.repository.ProduitRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Locale;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class ProduitService {

    /** Champs triables publiquement : prixAchat en est exclu pour ne pas laisser deviner les marges. */
    static final Set<String> TRIS_AUTORISES = Set.of("id", "nom", "reference", "prixUnitaire", "stock", "categorie", "dateCreation");

    private final ProduitRepository repository;

    public ProduitService(ProduitRepository repository) {
        this.repository = repository;
    }

    public Page<ProduitResponse> rechercher(String categorie, String motCle, Pageable pageable) {
        for (Sort.Order ordre : pageable.getSort()) {
            if (!TRIS_AUTORISES.contains(ordre.getProperty())) {
                throw new TriInvalideException(ordre.getProperty(), TRIS_AUTORISES);
            }
        }
        String cat = StringUtils.hasText(categorie) ? categorie.trim() : null;
        String motif = StringUtils.hasText(motCle) ? "%" + echapperLike(motCle.trim().toLowerCase(Locale.ROOT)) + "%" : null;
        return repository.rechercher(cat, motif, pageable).map(ProduitResponse::depuis);
    }

    public ProduitResponse trouver(Long id) {
        return ProduitResponse.depuis(charger(id));
    }

    public ProduitAdminResponse trouverPourAdmin(Long id) {
        return ProduitAdminResponse.depuis(charger(id));
    }

    @Transactional
    public ProduitAdminResponse creer(ProduitRequest r) {
        if (repository.existsByReference(r.reference())) {
            throw new ReferenceDejaUtiliseeException(r.reference());
        }
        Produit produit = new Produit(r.nom(), r.reference(), r.prixUnitaire(), r.prixAchat(),
                r.stock(), r.categorie(), r.estRetire());
        return ProduitAdminResponse.depuis(repository.saveAndFlush(produit));
    }

    /**
     * @param versionAttendue version lue par le client (en-tete If-Match), ou null pour ne pas verifier.
     *                        Si elle ne correspond plus, quelqu'un a modifie le produit entre-temps : 412.
     */
    @Transactional
    public ProduitAdminResponse remplacer(Long id, ProduitRequest r, Long versionAttendue) {
        Produit produit = charger(id);
        if (versionAttendue != null && versionAttendue != produit.getVersion()) {
            throw new VersionPerimeeException(id);
        }
        if (repository.existsByReferenceAndIdNot(r.reference(), id)) {
            throw new ReferenceDejaUtiliseeException(r.reference());
        }
        produit.modifier(r.nom(), r.reference(), r.prixUnitaire(), r.prixAchat(),
                r.stock(), r.categorie(), r.estRetire());
        return ProduitAdminResponse.depuis(repository.saveAndFlush(produit));
    }

    @Transactional
    public void supprimer(Long id) {
        repository.delete(charger(id));
    }

    @Transactional
    public ProduitAdminResponse sortirDuStock(Long id, int quantite) {
        if (repository.decrementerStock(id, quantite) == 0) {
            if (!repository.existsById(id)) {
                throw new ProduitIntrouvableException(id);
            }
            throw new StockInsuffisantException(id, quantite);
        }
        return trouverPourAdmin(id);
    }

    public StatistiquesResponse statistiques() {
        return new StatistiquesResponse(repository.count(), repository.valeurStockAuPrixAchat());
    }

    private Produit charger(Long id) {
        return repository.findById(id).orElseThrow(() -> new ProduitIntrouvableException(id));
    }

    /** Empeche un '%' ou un '_' saisi par l'utilisateur d'agir comme joker SQL. */
    private static String echapperLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
