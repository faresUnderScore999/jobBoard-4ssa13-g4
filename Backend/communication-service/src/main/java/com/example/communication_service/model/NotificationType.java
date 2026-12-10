package com.example.communication_service.model;

public enum NotificationType {
    // produites par communication-service lui-même
    DEMANDE_URGENTE, ESCALADE, TABLEAU_ADAPTE,
    // produites à partir des événements reçus des autres microservices
    RDV_CONFIRME, RDV_ANNULE, CHANGEMENT_PROGRAMME, NOTE_PARTAGEE, PROGRESSION
}
