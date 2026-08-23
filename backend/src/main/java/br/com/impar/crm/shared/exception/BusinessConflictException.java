package br.com.impar.crm.shared.exception;

/**
 * Violação de regra de negócio ou de unicidade — a requisição é sintaticamente válida, mas
 * conflita com o estado atual do sistema. Mapeado para {@code 409 Conflict}.
 */
public class BusinessConflictException extends RuntimeException {

    public BusinessConflictException(String message) {
        super(message);
    }
}
