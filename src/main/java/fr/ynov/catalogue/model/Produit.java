package fr.ynov.catalogue.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "produit", indexes = @Index(name = "idx_produit_categorie", columnList = "categorie"))
public class Produit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nom;

    @Column(nullable = false, unique = true, length = 50)
    private String reference;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal prixUnitaire;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal prixAchat;

    @Column(nullable = false)
    private int stock;

    @Column(nullable = false, length = 50)
    private String categorie;

    @Column(nullable = false)
    private boolean retire;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant dateCreation;

    /** Verrouillage optimiste : empeche deux modifications concurrentes de s'ecraser. */
    @Version
    private long version;

    protected Produit() {
        // requis par JPA
    }

    public Produit(String nom, String reference, BigDecimal prixUnitaire, BigDecimal prixAchat,
                   int stock, String categorie, boolean retire) {
        modifier(nom, reference, prixUnitaire, prixAchat, stock, categorie, retire);
    }

    public final void modifier(String nom, String reference, BigDecimal prixUnitaire, BigDecimal prixAchat,
                               int stock, String categorie, boolean retire) {
        this.nom = nom;
        this.reference = reference;
        this.prixUnitaire = prixUnitaire;
        this.prixAchat = prixAchat;
        this.stock = stock;
        this.categorie = categorie;
        this.retire = retire;
    }

    public StatutProduit getStatut() {
        if (retire) {
            return StatutProduit.RETIRE;
        }
        return stock > 0 ? StatutProduit.EN_VENTE : StatutProduit.EPUISE;
    }

    public Long getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getReference() {
        return reference;
    }

    public BigDecimal getPrixUnitaire() {
        return prixUnitaire;
    }

    public BigDecimal getPrixAchat() {
        return prixAchat;
    }

    public int getStock() {
        return stock;
    }

    public String getCategorie() {
        return categorie;
    }

    public boolean isRetire() {
        return retire;
    }

    public Instant getDateCreation() {
        return dateCreation;
    }

    public long getVersion() {
        return version;
    }
}
