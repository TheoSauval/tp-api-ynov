package fr.ynov.catalogue.exception;

import java.util.Set;

public class TriInvalideException extends RuntimeException {
    public TriInvalideException(String propriete, Set<String> autorisees) {
        super("Tri impossible sur '" + propriete + "'. Champs autorises : " + autorisees);
    }
}
