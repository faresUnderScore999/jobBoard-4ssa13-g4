package com.example.communication_service.integration;

import com.example.communication_service.exception.NotFoundException;
import com.example.communication_service.exception.RemoteServiceException;
import feign.FeignException;
import java.util.function.Supplier;

/** Traduit les erreurs Feign en erreurs métier du service. */
final class RemoteCall {

    private RemoteCall() {
    }

    static <T> T call(String service, String notFoundMessage, Supplier<T> call) {
        try {
            return call.get();
        } catch (FeignException.NotFound e) {
            throw new NotFoundException(notFoundMessage);
        } catch (FeignException e) {
            throw new RemoteServiceException(service, e);
        }
    }
}
