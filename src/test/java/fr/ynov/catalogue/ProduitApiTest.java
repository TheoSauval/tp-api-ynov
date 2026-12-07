package fr.ynov.catalogue;

import fr.ynov.catalogue.model.Produit;
import fr.ynov.catalogue.repository.ProduitRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProduitApiTest {

    private static final String PRODUIT_VALIDE = """
            {"nom":"Webcam HD","reference":"WEBCAM-06","prixUnitaire":39.90,"prixAchat":15.00,
             "stock":10,"categorie":"peripheriques"}""";

    @Autowired
    MockMvc mvc;

    @Autowired
    ProduitRepository repository;

    Produit clavier;
    Produit ecran;

    @BeforeEach
    void initialiser() {
        repository.deleteAll();
        clavier = repository.save(new Produit("Clavier mecanique", "CLAVIER-01", new BigDecimal("49.90"),
                new BigDecimal("21.50"), 50, "peripheriques", false));
        ecran = repository.save(new Produit("Ecran 27 pouces", "ECRAN-03", new BigDecimal("189.00"),
                new BigDecimal("120.00"), 2, "ecrans", false));
    }

    private static MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder requete) {
        return requete.with(httpBasic("admin", "test")).contentType(MediaType.APPLICATION_JSON);
    }

    // --- Lecture -------------------------------------------------------------------------------

    @Test
    void listePagineeSansPrixAchat() throws Exception {
        mvc.perform(get("/api/produits").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].prixAchat").doesNotExist())
                .andExpect(jsonPath("$.page.totalElements").value(2));
    }

    @Test
    void rechercheParCategorieEtMotCle() throws Exception {
        mvc.perform(get("/api/produits").param("categorie", "ecrans").param("q", "POUCES"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].reference").value("ECRAN-03"));
    }

    @Test
    void rechercheAvecJokerSqlNeRenvoieRien() throws Exception {
        mvc.perform(get("/api/produits").param("q", "%"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    void produitIntrouvableRenvoie404SansDetailTechnique() throws Exception {
        mvc.perform(get("/api/produits/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Produit 999999 introuvable"))
                .andExpect(jsonPath("$.trace").doesNotExist())
                .andExpect(jsonPath("$.exception").doesNotExist());
    }

    // --- Securite ------------------------------------------------------------------------------

    @Test
    void ecritureSansAuthentificationRefusee() throws Exception {
        mvc.perform(post("/api/produits").contentType(MediaType.APPLICATION_JSON).content(PRODUIT_VALIDE))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/produits/" + clavier.getId()))
                .andExpect(status().isUnauthorized());
        assertThat(repository.count()).isEqualTo(2);
    }

    @Test
    void statistiquesReserveesAdmin() throws Exception {
        mvc.perform(get("/api/produits/statistiques")).andExpect(status().isUnauthorized());
        // 50 x 21.50 + 2 x 120.00 = 1315.00
        mvc.perform(admin(get("/api/produits/statistiques")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreProduits").value(2))
                .andExpect(jsonPath("$.valeurStockAuPrixAchat").value(1315.00))
                .andExpect(jsonPath("$.baseDeDonnees").doesNotExist());
    }

    // --- Creation / modification / suppression ---------------------------------------------------

    @Test
    void creationRenvoie201AvecLocation() throws Exception {
        mvc.perform(admin(post("/api/produits")).content(PRODUIT_VALIDE))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/produits/")))
                .andExpect(jsonPath("$.statut").value("EN_VENTE"))
                .andExpect(jsonPath("$.dateCreation").exists());
    }

    @Test
    void creationAvecIdNEcrasePasUnProduitExistant() throws Exception {
        String avecId = PRODUIT_VALIDE.replace("{", "{\"id\":" + clavier.getId() + ",");
        mvc.perform(admin(post("/api/produits")).content(avecId)).andExpect(status().isCreated());
        assertThat(repository.findById(clavier.getId())).get()
                .extracting(Produit::getNom).isEqualTo("Clavier mecanique");
    }

    @Test
    void creationInvalideRenvoie400() throws Exception {
        mvc.perform(admin(post("/api/produits")).content("""
                        {"nom":"","reference":"x","prixUnitaire":-1,"prixAchat":1,"stock":-5,"categorie":"a"}"""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void referenceEnDoubleRenvoie409() throws Exception {
        mvc.perform(admin(post("/api/produits")).content(PRODUIT_VALIDE.replace("WEBCAM-06", "CLAVIER-01")))
                .andExpect(status().isConflict());
    }

    @Test
    void modificationParPut() throws Exception {
        mvc.perform(admin(put("/api/produits/" + ecran.getId())).content("""
                        {"nom":"Ecran 27 pouces 4K","reference":"ECRAN-03","prixUnitaire":249.00,"prixAchat":150.00,
                         "stock":0,"categorie":"ecrans"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nom").value("Ecran 27 pouces 4K"))
                .andExpect(jsonPath("$.statut").value("EPUISE"));
    }

    @Test
    void modificationProduitInexistantRenvoie404() throws Exception {
        mvc.perform(admin(put("/api/produits/999999")).content(PRODUIT_VALIDE))
                .andExpect(status().isNotFound());
    }

    @Test
    void suppression() throws Exception {
        mvc.perform(admin(delete("/api/produits/" + clavier.getId()))).andExpect(status().isNoContent());
        mvc.perform(admin(delete("/api/produits/" + clavier.getId()))).andExpect(status().isNotFound());
    }

    @Test
    void suppressionParGetImpossible() throws Exception {
        mvc.perform(get("/api/deleteProduit").param("id", clavier.getId().toString()));
        assertThat(repository.existsById(clavier.getId())).isTrue();
    }

    // --- Correctifs complementaires ---------------------------------------------------------------

    @Test
    void triSurChampInconnuRenvoie400() throws Exception {
        mvc.perform(get("/api/produits").param("sort", "foo"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void triSurPrixAchatInterdit() throws Exception {
        mvc.perform(get("/api/produits").param("sort", "prixAchat,desc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void triSurChampAutorise() throws Exception {
        mvc.perform(get("/api/produits").param("sort", "prixUnitaire,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].reference").value("ECRAN-03"));
    }

    @Test
    void erreurDeValidationIndiqueLesChamps() throws Exception {
        mvc.perform(admin(post("/api/produits")).content("""
                        {"nom":"","reference":"WEBCAM-06","prixUnitaire":39.90,"prixAchat":15.00,"stock":-1,"categorie":"a"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].champ", hasItem("nom")))
                .andExpect(jsonPath("$.erreurs[*].champ", hasItem("stock")));
    }

    @Test
    void stockDecimalRefuse() throws Exception {
        mvc.perform(admin(post("/api/produits")).content(PRODUIT_VALIDE.replace("\"stock\":10", "\"stock\":1.9")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void espacesRetiresAvantEnregistrement() throws Exception {
        mvc.perform(admin(post("/api/produits")).content(PRODUIT_VALIDE.replace("\"peripheriques\"", "\"  ecrans  \"")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.categorie").value("ecrans"));
        mvc.perform(get("/api/produits").param("categorie", "ecrans"))
                .andExpect(jsonPath("$.page.totalElements").value(2));
    }

    @Test
    void vueAdminExposeLePrixAchatEtUnEtag() throws Exception {
        mvc.perform(get("/api/admin/produits/" + clavier.getId())).andExpect(status().isUnauthorized());
        mvc.perform(admin(get("/api/admin/produits/" + clavier.getId())))
                .andExpect(status().isOk())
                .andExpect(header().string("ETag", "\"0\""))
                .andExpect(jsonPath("$.prixAchat").value(21.50));
    }

    @Test
    void putAvecVersionPerimeeRenvoie412() throws Exception {
        String modif = """
                {"nom":"Clavier v2","reference":"CLAVIER-01","prixUnitaire":59.90,"prixAchat":21.50,
                 "stock":50,"categorie":"peripheriques"}""";
        // Premier admin : modifie avec la bonne version -> la version passe a 1
        mvc.perform(admin(put("/api/produits/" + clavier.getId())).header("If-Match", "\"0\"").content(modif))
                .andExpect(status().isOk())
                .andExpect(header().string("ETag", "\"1\""));
        // Second admin : avait lu la version 0, sa modification est refusee au lieu d'ecraser la premiere
        mvc.perform(admin(put("/api/produits/" + clavier.getId())).header("If-Match", "\"0\"").content(modif))
                .andExpect(status().isPreconditionFailed());
    }

    @Test
    void erreur401AuFormatProblemDetail() throws Exception {
        mvc.perform(delete("/api/produits/" + clavier.getId()))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", containsString("Basic")))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.detail").value("Authentification requise"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void utilisateurNonAdminRecoit403() throws Exception {
        mvc.perform(delete("/api/produits/" + clavier.getId()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    // --- Stock -----------------------------------------------------------------------------------

    @Test
    void sortieDeStock() throws Exception {
        mvc.perform(admin(post("/api/produits/" + ecran.getId() + "/sorties-stock")).content("{\"quantite\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(0))
                .andExpect(jsonPath("$.statut").value("EPUISE"));
    }

    @Test
    void sortieDeStockInsuffisantRenvoie409() throws Exception {
        mvc.perform(admin(post("/api/produits/" + ecran.getId() + "/sorties-stock")).content("{\"quantite\":3}"))
                .andExpect(status().isConflict());
        assertThat(repository.findById(ecran.getId()).orElseThrow().getStock()).isEqualTo(2);
    }

    @Test
    void sortieDeStockNegativeRefusee() throws Exception {
        mvc.perform(admin(post("/api/produits/" + ecran.getId() + "/sorties-stock")).content("{\"quantite\":-10}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void sortieDeStockProduitInexistantRenvoie404() throws Exception {
        mvc.perform(admin(post("/api/produits/999999/sorties-stock")).content("{\"quantite\":1}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void sortiesDeStockConcurrentesNeFontPasPasserSousZero() throws Exception {
        int stockInitial = clavier.getStock(); // 50
        int appels = 80;
        ExecutorService pool = Executors.newFixedThreadPool(16);
        try {
            List<Callable<Integer>> taches = new ArrayList<>();
            for (int i = 0; i < appels; i++) {
                taches.add(() -> mvc.perform(admin(post("/api/produits/" + clavier.getId() + "/sorties-stock"))
                        .content("{\"quantite\":1}")).andReturn().getResponse().getStatus());
            }
            long succes = 0;
            for (Future<Integer> f : pool.invokeAll(taches)) {
                if (f.get() == 200) {
                    succes++;
                }
            }
            assertThat(succes).isEqualTo(stockInitial);
            assertThat(repository.findById(clavier.getId()).orElseThrow().getStock()).isZero();
        } finally {
            pool.shutdown();
        }
    }
}
