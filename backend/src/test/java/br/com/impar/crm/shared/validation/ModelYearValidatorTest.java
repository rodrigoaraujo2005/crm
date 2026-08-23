package br.com.impar.crm.shared.validation;

import java.time.Year;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Validação de ano-modelo")
class ModelYearValidatorTest {

    private final ModelYearValidator validator = new ModelYearValidator();

    @Test
    @DisplayName("aceita nulo — obrigatoriedade é responsabilidade de @NotNull")
    void acceptsNull() {
        assertThat(validator.isValid(null, null)).isTrue();
    }

    @Test
    @DisplayName("aceita o ano seguinte ao atual, porque montadoras antecipam o modelo")
    void acceptsNextYear() {
        assertThat(validator.isValid(Year.now().getValue() + 1, null)).isTrue();
    }

    @Test
    @DisplayName("rejeita dois anos à frente")
    void rejectsTwoYearsAhead() {
        assertThat(validator.isValid(Year.now().getValue() + 2, null)).isFalse();
    }

    @Test
    @DisplayName("respeita o limite inferior de 1900")
    void enforcesLowerBound() {
        assertThat(validator.isValid(1900, null)).isTrue();
        assertThat(validator.isValid(1899, null)).isFalse();
    }
}
