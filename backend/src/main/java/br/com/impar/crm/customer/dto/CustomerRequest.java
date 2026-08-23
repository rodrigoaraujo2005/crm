package br.com.impar.crm.customer.dto;

import br.com.impar.crm.customer.MainInterest;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Dados de entrada para criar ou atualizar um cliente.
 *
 * <p>O construtor compacto normaliza antes da validação: o telefone é reduzido a dígitos — a API
 * aceita {@code "(11) 98888-7777"} e persiste {@code "11988887777"} (P-13) — e o e-mail vai para
 * minúsculas, coerente com o índice único case-insensitive do banco (P-09).
 */
@Schema(name = "ClienteRequest", description = "Dados para cadastro ou edição de um cliente")
public record CustomerRequest(
    @Schema(description = "Nome completo", example = "Ana Beatriz Souza")
        @NotBlank(message = "é obrigatório")
        @Size(min = 3, max = 120, message = "deve ter entre 3 e 120 caracteres")
        String name,
    @Schema(description = "E-mail", example = "ana.souza@example.com")
        @NotBlank(message = "é obrigatório")
        @Email(message = "deve ser um e-mail válido")
        @Size(max = 160, message = "deve ter no máximo 160 caracteres")
        String email,
    @Schema(
            description = "Telefone com DDD. Aceita máscara; é armazenado apenas com dígitos.",
            example = "(11) 98888-7777")
        @NotBlank(message = "é obrigatório")
        @Pattern(regexp = "\\d{10,11}", message = "deve ter 10 ou 11 dígitos, incluindo o DDD")
        String phone,
    @Schema(description = "Interesse principal", example = "SUV") @NotNull(message = "é obrigatório")
        MainInterest mainInterest) {

    public CustomerRequest {
        name = name == null ? null : name.trim();
        email = email == null ? null : email.trim().toLowerCase();
        phone = phone == null ? null : phone.replaceAll("\\D", "");
    }
}
