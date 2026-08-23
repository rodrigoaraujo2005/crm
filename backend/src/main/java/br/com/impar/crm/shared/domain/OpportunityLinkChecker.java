package br.com.impar.crm.shared.domain;

import java.util.UUID;

/**
 * Consulta se um veículo ou cliente ainda possui oportunidades vinculadas.
 *
 * <p>Existe para inverter a dependência: veículo e cliente precisam dessa informação para aplicar
 * a regra P-07 (exclusão bloqueada quando há vínculo), mas não devem depender do pacote de
 * oportunidades — que, por sua vez, depende dos dois. A interface mora aqui, no pacote comum, e a
 * implementação vive junto das oportunidades.
 */
public interface OpportunityLinkChecker {

    boolean existsForVehicle(UUID vehicleId);

    boolean existsForCustomer(UUID customerId);
}
