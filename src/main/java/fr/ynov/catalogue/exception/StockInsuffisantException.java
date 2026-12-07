package fr.ynov.catalogue.exception;

public class StockInsuffisantException extends RuntimeException {
    public StockInsuffisantException(Long id, int demande) {
        super("Stock insuffisant pour le produit " + id + " (quantite demandee : " + demande + ")");
    }
}
