package br.com.impar.crm.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Contratos do fluxo de autenticação. */
public final class AuthDtos {

    private AuthDtos() {}

    @Schema(name = "LoginRequest", description = "Credenciais de acesso")
    public record LoginRequest(
        @Schema(example = "admin@impar.local")
            @NotBlank(message = "é obrigatório")
            @Email(message = "deve ser um e-mail válido")
            String email,
        @Schema(example = "sua-senha-local")
            @NotBlank(message = "é obrigatória")
            @Size(max = 120, message = "deve ter no máximo 120 caracteres")
            String password) {

        public LoginRequest {
            email = email == null ? null : email.trim().toLowerCase();
        }
    }

    @Schema(name = "LoginResponse", description = "Token de acesso e dados do usuário autenticado")
    public record LoginResponse(
        @Schema(description = "Token JWT a enviar em Authorization: Bearer <token>") String token,
        @Schema(description = "Validade do token em segundos", example = "7200") long expiresIn,
        @Schema(description = "Usuário autenticado") UserResponse user) {}

    @Schema(name = "UsuarioResponse", description = "Usuário autenticado")
    public record UserResponse(String email, String name) {}
}
