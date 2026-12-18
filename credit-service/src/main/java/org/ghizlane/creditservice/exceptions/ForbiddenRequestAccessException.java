package org.ghizlane.creditservice.exceptions;

public class ForbiddenRequestAccessException extends RuntimeException {

    public ForbiddenRequestAccessException() {
        super("Vous n'avez pas accès à cette demande.");
    }
}
