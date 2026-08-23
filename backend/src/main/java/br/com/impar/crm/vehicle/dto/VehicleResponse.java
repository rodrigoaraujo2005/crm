package br.com.impar.crm.vehicle.dto;

import br.com.impar.crm.vehicle.Vehicle;
import br.com.impar.crm.vehicle.VehicleStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Representação de um veículo devolvida pela API. */
@Schema(name = "VeiculoResponse", description = "Veículo cadastrado")
public record VehicleResponse(
    UUID id,
    String brand,
    String model,
    Integer modelYear,
    BigDecimal price,
    String color,
    Integer mileage,
    VehicleStatus status,
    Instant createdAt,
    Instant updatedAt) {

    public static VehicleResponse from(Vehicle vehicle) {
        return new VehicleResponse(
            vehicle.getId(),
            vehicle.getBrand(),
            vehicle.getModel(),
            vehicle.getModelYear(),
            vehicle.getPrice(),
            vehicle.getColor(),
            vehicle.getMileage(),
            vehicle.getStatus(),
            vehicle.getCreatedAt(),
            vehicle.getUpdatedAt());
    }

    /** Resumo usado quando o veículo aparece embutido em outro recurso (ex.: oportunidade). */
    @Schema(name = "VeiculoResumo", description = "Identificação resumida de um veículo")
    public record Summary(UUID id, String brand, String model, Integer modelYear, VehicleStatus status) {

        public static Summary from(Vehicle vehicle) {
            return new Summary(
                vehicle.getId(),
                vehicle.getBrand(),
                vehicle.getModel(),
                vehicle.getModelYear(),
                vehicle.getStatus());
        }
    }
}
