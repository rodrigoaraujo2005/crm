package br.com.impar.crm.auth;

import br.com.impar.crm.auth.dto.AuthDtos.LoginRequest;
import br.com.impar.crm.auth.dto.AuthDtos.LoginResponse;
import br.com.impar.crm.auth.dto.AuthDtos.UserResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
        UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    /**
     * Autentica e emite o token.
     *
     * <p>E-mail inexistente e senha errada produzem exatamente a mesma resposta: distinguir os dois
     * casos permitiria enumerar quais e-mails têm conta.
     */
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        User user = userRepository
            .findByEmailIgnoringCase(request.email())
            .orElse(null);

        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            // Log sem o e-mail tentado: não vaza dado pessoal para quem tiver acesso ao log.
            log.warn("Tentativa de login rejeitada.");
            throw new BadCredentialsException("E-mail ou senha inválidos.");
        }

        return new LoginResponse(
            jwtService.generateToken(user),
            jwtService.getExpirationSeconds(),
            new UserResponse(user.getEmail(), user.getName()));
    }

    @Transactional(readOnly = true)
    public UserResponse currentUser(String email) {
        return userRepository
            .findByEmailIgnoringCase(email)
            .map(user -> new UserResponse(user.getEmail(), user.getName()))
            .orElseThrow(() -> new BadCredentialsException("Sessão inválida."));
    }
}
