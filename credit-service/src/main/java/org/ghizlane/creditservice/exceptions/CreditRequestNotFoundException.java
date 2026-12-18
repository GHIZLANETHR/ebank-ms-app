package org.ghizlane.creditservice.exceptions;

public class CreditRequestNotFoundException extends RuntimeException {

    public CreditRequestNotFoundException(String reference) {
        super("Demande introuvable : " + reference);
    }
}
