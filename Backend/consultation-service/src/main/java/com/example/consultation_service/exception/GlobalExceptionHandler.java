package com.example.consultation_service.exception;

import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

// Traduit les erreurs des appels Feign en erreurs HTTP claires
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(FeignException.class)
    public ResponseEntity<Map<String, Object>> handleFeign(FeignException e) {
        HttpStatus status;
        String message;

        if (e.status() == 404) {
            status = HttpStatus.NOT_FOUND;
            message = "Ressource introuvable dans le service distant";
        } else if (e.status() == -1 || e.status() == 503) {
            // -1 = service arrêté, injoignable ou trop lent (timeout)
            status = HttpStatus.SERVICE_UNAVAILABLE;
            message = "Service distant indisponible, réessayez plus tard";
        } else {
            status = HttpStatus.BAD_GATEWAY;
            message = "Erreur renvoyée par le service distant";
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        body.put("appel", e.request() != null ? e.request().url() : "inconnu");

        return ResponseEntity.status(status).body(body);
    }
}