package fr.ynov.catalogue.exception;

public class VersionPerimeeException extends RuntimeException {
    public VersionPerimeeException(Long id) {
        super("Le produit " + id + " a ete modifie entre-temps, rechargez-le puis reessayez");
    }
}
