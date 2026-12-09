package com.example.communication_service.model;

/** Cycle de vie d'une demande : SENT -> ACKNOWLEDGED -> RESOLVED (pas de retour en arrière). */
public enum RequestStatus {
    SENT, ACKNOWLEDGED, RESOLVED;

    public boolean canMoveTo(RequestStatus next) {
        return next.ordinal() == this.ordinal() + 1;
    }
}
