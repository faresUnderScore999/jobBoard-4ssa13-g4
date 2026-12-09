package com.example.communication_service.exception;

/** Un microservice appelé est indisponible ou a répondu en erreur (HTTP 503). */
public class RemoteServiceException extends RuntimeException {
    public RemoteServiceException(String service, Throwable cause) {
        super("Le service " + service + " est indisponible : " + cause.getMessage(), cause);
    }
}
