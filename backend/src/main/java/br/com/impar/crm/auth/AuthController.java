package br.com.impar.crm.auth;

import br.com.impar.crm.auth.dto.AuthDtos.LoginRequest;
import br.com.impar.crm.auth.dto.AuthDtos.LoginResponse;
import br.com.impar.crm.auth.dto.AuthDtos.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Autenticação", description = "Login e sessão")
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    @Operation(
        summary = "Autentica e devolve um token JWT",
        description =
            "Envie o token nas demais requisições no cabeçalho `Authorization: Bearer <token>`. "
                + "Credenciais inválidas retornam 401 sem distinguir e-mail inexistente de senha errada.")
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return service.login(request);
    }

    @Operation(
        summary = "Dados do usuário autenticado",
        description = "Usado pelo frontend para revalidar a sessão ao recarregar a página.",
        security = @SecurityRequirement(name = "bearerAuth"))
    @GetMapping("/me")
    public UserResponse me(Principal principal) {
        return service.currentUser(principal.getName());
    }
}
