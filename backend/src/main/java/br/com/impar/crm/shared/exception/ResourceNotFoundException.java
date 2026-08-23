package br.com.impar.crm.shared.exception;

import java.util.UUID;

/** Recurso inexistente. Mapeado para {@code 404 Not Found}. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public static ResourceNotFoundException of(String resource, UUID id) {
        return new ResourceNotFoundException("%s de id %s não encontrado(a)".formatted(resource, id));
    }
}
