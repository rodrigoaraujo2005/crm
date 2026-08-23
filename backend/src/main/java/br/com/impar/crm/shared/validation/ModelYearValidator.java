package br.com.impar.crm.shared.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.time.Year;

/** Implementação de {@link ModelYear}. Nulo é aceito — obrigatoriedade é papel de {@code @NotNull}. */
public class ModelYearValidator implements ConstraintValidator<ModelYear, Integer> {

    /**
     * Maior ano-modelo aceito. Calculado a cada validação, e não uma vez na inicialização, para que
     * uma aplicação que atravesse a virada do ano continue aceitando o modelo do ano seguinte.
     */
    static int maxAllowed() {
        return Year.now().getValue() + 1;
    }

    @Override
    public boolean isValid(Integer value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        return value >= ModelYear.MIN_YEAR && value <= maxAllowed();
    }
}
