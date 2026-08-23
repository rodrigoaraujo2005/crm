package br.com.impar.crm.shared.web;

import br.com.impar.crm.shared.exception.BusinessConflictException;
import br.com.impar.crm.shared.exception.ResourceNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.net.URI;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Tradução central de exceções para respostas RFC 9457 ({@link ProblemDetail}).
 *
 * <p>Duas garantias de segurança valem para todos os handlers:
 *
 * <ul>
 *   <li><strong>nenhum stack trace ou detalhe interno vai para o cliente</strong> — falhas
 *       inesperadas devolvem uma mensagem genérica acompanhada de um {@code traceId}, e o detalhe
 *       real fica só no log do servidor;
 *   <li>mensagens de erro não repetem dados sensíveis enviados na requisição.
 * </ul>
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);
    private static final String TYPE_PREFIX = "https://crm.impar/errors/";

    /** Um erro de campo específico, devolvido na propriedade {@code errors}. */
    public record FieldErrorDetail(String field, String message) {}

    // --- 400: corpo inválido ------------------------------------------------

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handleInvalidBody(MethodArgumentNotValidException ex, HttpServletRequest request) {
        List<FieldErrorDetail> errors = ex.getBindingResult().getFieldErrors().stream()
            .map(fieldError -> new FieldErrorDetail(fieldError.getField(), fieldError.getDefaultMessage()))
            .sorted(Comparator.comparing(FieldErrorDetail::field))
            .toList();

        ProblemDetail problem = build(
            HttpStatus.BAD_REQUEST,
            "validation",
            "Dados inválidos",
            "Um ou mais campos estão inválidos.",
            request);
        problem.setProperty("errors", errors);
        return problem;
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    ProblemDetail handleInvalidParameters(HandlerMethodValidationException ex, HttpServletRequest request) {
        List<FieldErrorDetail> errors = ex.getAllValidationResults().stream()
            .flatMap(result -> result.getResolvableErrors().stream()
                .map(error -> new FieldErrorDetail(
                    result.getMethodParameter().getParameterName(), error.getDefaultMessage())))
            .toList();

        ProblemDetail problem = build(
            HttpStatus.BAD_REQUEST,
            "validation",
            "Parâmetros inválidos",
            "Um ou mais parâmetros da requisição estão inválidos.",
            request);
        problem.setProperty("errors", errors);
        return problem;
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ProblemDetail handleConstraintViolation(ConstraintViolationException ex, HttpServletRequest request) {
        List<FieldErrorDetail> errors = ex.getConstraintViolations().stream()
            .map(violation -> new FieldErrorDetail(
                violation.getPropertyPath().toString(), violation.getMessage()))
            .sorted(Comparator.comparing(FieldErrorDetail::field))
            .toList();

        ProblemDetail problem = build(
            HttpStatus.BAD_REQUEST,
            "validation",
            "Dados inválidos",
            "Um ou mais campos estão inválidos.",
            request);
        problem.setProperty("errors", errors);
        return problem;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail handleUnreadableBody(HttpMessageNotReadableException ex, HttpServletRequest request) {
        // A causa costuma conter o valor enviado; fica só no log, nunca na resposta.
        log.debug("Corpo de requisição ilegível em {}: {}", request.getRequestURI(), ex.getMessage());
        return build(
            HttpStatus.BAD_REQUEST,
            "malformed-request",
            "Requisição malformada",
            "O corpo da requisição não pôde ser lido. Verifique o JSON enviado e os valores dos campos.",
            request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ProblemDetail handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        ProblemDetail problem = build(
            HttpStatus.BAD_REQUEST,
            "validation",
            "Parâmetro inválido",
            "O parâmetro '%s' recebeu um valor incompatível com o tipo esperado.".formatted(ex.getName()),
            request);
        problem.setProperty(
            "errors", List.of(new FieldErrorDetail(ex.getName(), "valor não reconhecido")));
        return problem;
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    ProblemDetail handleMissingParameter(
        MissingServletRequestParameterException ex, HttpServletRequest request) {
        ProblemDetail problem = build(
            HttpStatus.BAD_REQUEST,
            "validation",
            "Parâmetro obrigatório ausente",
            "O parâmetro '%s' é obrigatório.".formatted(ex.getParameterName()),
            request);
        problem.setProperty(
            "errors", List.of(new FieldErrorDetail(ex.getParameterName(), "é obrigatório")));
        return problem;
    }

    /** Ordenação por um campo que não existe na entidade (ex.: {@code ?sort=inexistente,asc}). */
    @ExceptionHandler(PropertyReferenceException.class)
    ProblemDetail handleUnknownSortProperty(PropertyReferenceException ex, HttpServletRequest request) {
        return build(
            HttpStatus.BAD_REQUEST,
            "validation",
            "Ordenação inválida",
            "Não existe um campo '%s' para ordenar.".formatted(ex.getPropertyName()),
            request);
    }

    // --- 404 / 405 / 415 ----------------------------------------------------

    @ExceptionHandler(ResourceNotFoundException.class)
    ProblemDetail handleNotFound(ResourceNotFoundException ex, HttpServletRequest request) {
        return build(
            HttpStatus.NOT_FOUND, "not-found", "Recurso não encontrado", ex.getMessage(), request);
    }

    /**
     * URL que não corresponde a nenhum endpoint. Precisa de tratamento próprio: sem ele a exceção
     * cairia no handler genérico e um simples erro de digitação na rota viraria um 500.
     */
    @ExceptionHandler(NoResourceFoundException.class)
    ProblemDetail handleUnknownRoute(NoResourceFoundException ex, HttpServletRequest request) {
        return build(
            HttpStatus.NOT_FOUND,
            "not-found",
            "Recurso não encontrado",
            "Não existe um endpoint para este caminho.",
            request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ProblemDetail handleMethodNotAllowed(
        HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
        return build(
            HttpStatus.METHOD_NOT_ALLOWED,
            "method-not-allowed",
            "Método não permitido",
            "O método %s não é aceito neste endpoint.".formatted(ex.getMethod()),
            request);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ProblemDetail handleUnsupportedMediaType(
        HttpMediaTypeNotSupportedException ex, HttpServletRequest request) {
        return build(
            HttpStatus.UNSUPPORTED_MEDIA_TYPE,
            "unsupported-media-type",
            "Formato não suportado",
            "Envie o corpo da requisição como application/json.",
            request);
    }

    // --- 401 ----------------------------------------------------------------

    /**
     * Credenciais inválidas no login.
     *
     * <p>A mensagem é sempre a mesma para e-mail inexistente e para senha errada — distinguir os
     * dois permitiria descobrir quais e-mails têm conta.
     */
    @ExceptionHandler(BadCredentialsException.class)
    ProblemDetail handleBadCredentials(BadCredentialsException ex, HttpServletRequest request) {
        return build(
            HttpStatus.UNAUTHORIZED,
            "unauthorized",
            "Não autenticado",
            "E-mail ou senha inválidos.",
            request);
    }

    // --- 409 ----------------------------------------------------------------

    @ExceptionHandler(BusinessConflictException.class)
    ProblemDetail handleBusinessConflict(BusinessConflictException ex, HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, "conflict", "Conflito", ex.getMessage(), request);
    }

    /**
     * Rede de segurança do banco: unicidade e chaves estrangeiras. As regras que chegam até aqui
     * já deveriam ter sido barradas antes com uma mensagem melhor — por isso o log em WARN.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail handleDataIntegrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.warn("Violação de integridade não tratada em {}", request.getRequestURI(), ex);
        return build(
            HttpStatus.CONFLICT,
            "conflict",
            "Conflito",
            "A operação viola uma restrição de integridade dos dados.",
            request);
    }

    // --- 500 ----------------------------------------------------------------

    @ExceptionHandler(Exception.class)
    ProblemDetail handleUnexpected(Exception ex, HttpServletRequest request) {
        String traceId = UUID.randomUUID().toString();
        log.error("Falha inesperada [traceId={}] em {}", traceId, request.getRequestURI(), ex);

        ProblemDetail problem = build(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "internal-error",
            "Erro interno",
            "Ocorreu um erro inesperado. Informe o identificador abaixo ao suporte.",
            request);
        problem.setProperty("traceId", traceId);
        return problem;
    }

    // --- helper -------------------------------------------------------------

    private ProblemDetail build(
        HttpStatus status, String typeSlug, String title, String detail, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create(TYPE_PREFIX + typeSlug));
        problem.setTitle(title);
        problem.setInstance(URI.create(request.getRequestURI()));
        return problem;
    }
}
