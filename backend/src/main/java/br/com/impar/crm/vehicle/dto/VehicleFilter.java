package br.com.impar.crm.vehicle.dto;

import br.com.impar.crm.shared.validation.ModelYear;
import br.com.impar.crm.vehicle.VehicleStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Filtros da consulta de veículos. Todos os campos são opcionais e combináveis — cada um que vier
 * preenchido vira um predicado adicional em {@link br.com.impar.crm.vehicle.VehicleSpecifications}.
 */
@Schema(name = "VeiculoFiltro", description = "Filtros opcionais da consulta de veículos")
public record VehicleFilter(
    @Schema(description = "Busca livre em marca e modelo", example = "corolla")
        @Size(max = 80, message = "deve ter no máximo 80 caracteres")
        String q,
    @Schema(description = "Marca exata (sem diferenciar maiúsculas)", example = "Toyota")
        @Size(max = 60, message = "deve ter no máximo 60 caracteres")
        String brand,
    @Schema(description = "Situação comercial") VehicleStatus status,
    @Schema(description = "Ano-modelo mínimo", example = "2020") @ModelYear Integer yearMin,
    @Schema(description = "Ano-modelo máximo", example = "2025") @ModelYear Integer yearMax,
    @Schema(description = "Preço mínimo", example = "50000") @PositiveOrZero(message = "não pode ser negativo")
        BigDecimal priceMin,
    @Schema(description = "Preço máximo", example = "200000") @PositiveOrZero(message = "não pode ser negativo")
        BigDecimal priceMax) {}
