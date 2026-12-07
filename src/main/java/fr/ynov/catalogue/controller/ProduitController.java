package fr.ynov.catalogue.controller;

import fr.ynov.catalogue.dto.ProduitAdminResponse;
import fr.ynov.catalogue.dto.ProduitRequest;
import fr.ynov.catalogue.dto.ProduitResponse;
import fr.ynov.catalogue.dto.SortieStockRequest;
import fr.ynov.catalogue.dto.StatistiquesResponse;
import fr.ynov.catalogue.exception.VersionPerimeeException;
import fr.ynov.catalogue.service.ProduitService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
public class ProduitController {

    private static final String PRODUITS = "/api/produits";

    private final ProduitService service;

    public ProduitController(ProduitService service) {
        this.service = service;
    }

    // --- Lecture publique ------------------------------------------------------------------------

    /** Liste paginee, filtrable : GET /api/produits?categorie=ecrans&q=pouces&page=0&size=20&sort=prixUnitaire,desc */
    @GetMapping(PRODUITS)
    public Page<ProduitResponse> lister(@RequestParam(required = false) @Size(max = 50) String categorie,
                                        @RequestParam(name = "q", required = false) @Size(max = 100) String motCle,
                                        @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.ASC)
                                        Pageable pageable) {
        return service.rechercher(categorie, motCle, pageable);
    }

    @GetMapping(PRODUITS + "/{id}")
    public ProduitResponse trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    // --- Administration --------------------------------------------------------------------------

    /** Vue complete (prix d'achat, version) : c'est elle qu'il faut lire avant un PUT. ETag = version. */
    @GetMapping("/api/admin/produits/{id}")
    public ResponseEntity<ProduitAdminResponse> trouverPourAdmin(@PathVariable Long id) {
        return avecEtag(ResponseEntity.ok(), service.trouverPourAdmin(id));
    }

    @PostMapping(PRODUITS)
    public ResponseEntity<ProduitAdminResponse> creer(@Valid @RequestBody ProduitRequest requete) {
        ProduitAdminResponse cree = service.creer(requete);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(cree.id()).toUri();
        return avecEtag(ResponseEntity.created(location), cree);
    }

    /**
     * Remplacement complet. Envoyer l'en-tete If-Match avec l'ETag recu lors de la lecture :
     * si le produit a ete modifie entre-temps par quelqu'un d'autre, la reponse est 412 au lieu d'ecraser ses changements.
     */
    @PutMapping(PRODUITS + "/{id}")
    public ResponseEntity<ProduitAdminResponse> remplacer(@PathVariable Long id,
                                                          @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) String ifMatch,
                                                          @Valid @RequestBody ProduitRequest requete) {
        return avecEtag(ResponseEntity.ok(), service.remplacer(id, requete, versionDepuisIfMatch(id, ifMatch)));
    }

    @DeleteMapping(PRODUITS + "/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        service.supprimer(id);
    }

    /** Sortie de stock (vente, casse...) : renvoie le produit avec son stock a jour. */
    @PostMapping(PRODUITS + "/{id}/sorties-stock")
    public ResponseEntity<ProduitAdminResponse> sortirDuStock(@PathVariable Long id,
                                                              @Valid @RequestBody SortieStockRequest requete) {
        return avecEtag(ResponseEntity.ok(), service.sortirDuStock(id, requete.quantite()));
    }

    @GetMapping(PRODUITS + "/statistiques")
    public StatistiquesResponse statistiques() {
        return service.statistiques();
    }

    // ---------------------------------------------------------------------------------------------

    private static ResponseEntity<ProduitAdminResponse> avecEtag(ResponseEntity.BodyBuilder builder, ProduitAdminResponse p) {
        return builder.eTag(Long.toString(p.version())).body(p);
    }

    /** "If-Match: \"3\"" (ou W/"3") -> 3 ; absent -> null ; illisible -> 412. */
    private static Long versionDepuisIfMatch(Long id, String ifMatch) {
        if (ifMatch == null || ifMatch.isBlank()) {
            return null;
        }
        String valeur = ifMatch.strip();
        if (valeur.startsWith("W/")) {
            valeur = valeur.substring(2);
        }
        valeur = valeur.replace("\"", "");
        try {
            return Long.parseLong(valeur);
        } catch (NumberFormatException e) {
            throw new VersionPerimeeException(id);
        }
    }
}
