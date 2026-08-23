package br.com.impar.crm.shared.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.ANNOTATION_TYPE;
import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.ElementType.RECORD_COMPONENT;

/**
 * Ano-modelo válido: entre 1900 e o ano seguinte ao atual.
 *
 * <p>O limite superior é dinâmico porque montadoras vendem o modelo do ano seguinte ainda no ano
 * corrente. Uma anotação {@code @Max} com valor fixo ficaria errada na virada do ano.
 */
@Documented
@Constraint(validatedBy = ModelYearValidator.class)
@Target({FIELD, PARAMETER, ANNOTATION_TYPE, RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface ModelYear {

    int MIN_YEAR = 1900;

    String message() default "deve estar entre 1900 e o ano seguinte ao atual";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
