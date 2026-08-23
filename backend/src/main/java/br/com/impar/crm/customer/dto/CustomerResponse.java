package br.com.impar.crm.customer.dto;

import br.com.impar.crm.customer.Customer;
import br.com.impar.crm.customer.MainInterest;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/** Representação de um cliente devolvida pela API. */
@Schema(name = "ClienteResponse", description = "Cliente cadastrado")
public record CustomerResponse(
    UUID id,
    String name,
    String email,
    String phone,
    MainInterest mainInterest,
    Instant createdAt,
    Instant updatedAt) {

    public static CustomerResponse from(Customer customer) {
        return new CustomerResponse(
            customer.getId(),
            customer.getName(),
            customer.getEmail(),
            customer.getPhone(),
            customer.getMainInterest(),
            customer.getCreatedAt(),
            customer.getUpdatedAt());
    }

    /** Resumo usado quando o cliente aparece embutido em outro recurso (ex.: oportunidade). */
    @Schema(name = "ClienteResumo", description = "Identificação resumida de um cliente")
    public record Summary(UUID id, String name, String email) {

        public static Summary from(Customer customer) {
            return new Summary(customer.getId(), customer.getName(), customer.getEmail());
        }
    }
}
