package br.com.impar.crm.vehicle.dto;

import br.com.impar.crm.shared.validation.ModelYear;
import br.com.impar.crm.vehicle.VehicleStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Dados de entrada para criar ou atualizar um veículo.
 *
 * <p>O construtor compacto normaliza os textos antes da validação, de modo que {@code "  "} seja
 * rejeitado por {@code @NotBlank} e que espaços nas bordas nunca cheguem ao banco.
 */
@Schema(name = "VeiculoRequest", description = "Dados para cadastro ou edição de um veículo")
public record VehicleRequest(
    @Schema(description = "Marca", example = "Volkswagen")
        @NotBlank(message = "é obrigatória")
        @Size(min = 2, max = 60, message = "deve ter entre 2 e 60 caracteres")
        String brand,
    @Schema(description = "Modelo", example = "T-Cross Highline")
        @NotBlank(message = "é obrigatório")
        @Size(min = 1, max = 80, message = "deve ter no máximo 80 caracteres")
        String model,
    @Schema(description = "Ano-modelo", example = "2024")
        @NotNull(message = "é obrigatório")
        @ModelYear
        Integer modelYear,
    @Schema(description = "Preço de venda em reais", example = "139900.00")
        @NotNull(message = "é obrigatório")
        @PositiveOrZero(message = "não pode ser negativo")
        @DecimalMax(value = "9999999999.99", message = "excede o valor máximo permitido")
        BigDecimal price,
    @Schema(description = "Cor", example = "Prata")
        @NotBlank(message = "é obrigatória")
        @Size(max = 40, message = "deve ter no máximo 40 caracteres")
        String color,
    @Schema(description = "Quilometragem", example = "18500")
        @NotNull(message = "é obrigatória")
        @PositiveOrZero(message = "não pode ser negativa")
        Integer mileage,
    @Schema(description = "Situação comercial do veículo", example = "AVAILABLE")
        @NotNull(message = "é obrigatório")
        VehicleStatus status) {

    public VehicleRequest {
        brand = trim(brand);
        model = trim(model);
        color = trim(color);
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }
}
