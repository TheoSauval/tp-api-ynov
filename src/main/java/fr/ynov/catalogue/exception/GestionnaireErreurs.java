package fr.ynov.catalogue.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.context.request.WebRequest;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.List;
import java.util.Map;

/**
 * Transforme les exceptions en reponses RFC 9457 (application/problem+json) avec le bon code HTTP.
 * Les erreurs de validation (400), JSON illisible, methode non supportee... sont gerees par la classe parente.
 * Aucun detail technique (stack trace, classe d'exception) n'est renvoye au client.
 */
@RestControllerAdvice
public class GestionnaireErreurs extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GestionnaireErreurs.class);

    @ExceptionHandler(ProduitIntrouvableException.class)
    ProblemDetail introuvable(ProduitIntrouvableException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler({TriInvalideException.class, PropertyReferenceException.class})
    ProblemDetail requeteInvalide(RuntimeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(VersionPerimeeException.class)
    ProblemDetail versionPerimee(VersionPerimeeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.PRECONDITION_FAILED, e.getMessage());
    }

    /** Erreurs de validation : on precise quel champ est en cause et pourquoi. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex, HttpHeaders headers,
                                                                  HttpStatusCode status, WebRequest request) {
        List<Map<String, String>> erreurs = ex.getBindingResult().getFieldErrors().stream()
                .map(f -> Map.of("champ", f.getField(),
                        "message", f.getDefaultMessage() == null ? "invalide" : f.getDefaultMessage()))
                .toList();
        ProblemDetail corps = ex.getBody();
        corps.setDetail("Donnees invalides");
        corps.setProperty("erreurs", erreurs);
        return handleExceptionInternal(ex, corps, headers, status, request);
    }

    @ExceptionHandler({ReferenceDejaUtiliseeException.class, StockInsuffisantException.class})
    ProblemDetail conflitMetier(RuntimeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ProblemDetail modificationConcurrente(ObjectOptimisticLockingFailureException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "Le produit a ete modifie entre-temps, rechargez-le puis reessayez");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail integrite(DataIntegrityViolationException e) {
        LOG.warn("Violation de contrainte en base", e);
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Donnees en conflit avec un produit existant");
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail inattendue(Exception e) {
        LOG.error("Erreur inattendue", e);
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur interne");
    }
}
