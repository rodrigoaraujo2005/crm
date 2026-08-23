import { MainInterest, MAIN_INTERESTS } from './models/customer';
import { OpportunityStatus, OPPORTUNITY_STATUSES } from './models/opportunity';
import { VehicleStatus, VEHICLE_STATUSES } from './models/vehicle';

/**
 * Tradução dos enums da API para pt-BR.
 *
 * Fica tudo num arquivo só (premissa D7: código e API em inglês, interface em português) para que a
 * tradução seja um ponto único — nenhum template repete um rótulo solto.
 */

export const VEHICLE_STATUS_LABEL: Record<VehicleStatus, string> = {
  AVAILABLE: 'Disponível',
  RESERVED: 'Reservado',
  SOLD: 'Vendido',
};

export const OPPORTUNITY_STATUS_LABEL: Record<OpportunityStatus, string> = {
  NEW_LEAD: 'Novo lead',
  IN_NEGOTIATION: 'Em negociação',
  PROPOSAL_SENT: 'Proposta enviada',
  SOLD: 'Vendido',
  LOST: 'Perdido',
};

export const MAIN_INTEREST_LABEL: Record<MainInterest, string> = {
  SUV: 'SUV',
  HATCH: 'Hatch',
  SEDAN: 'Sedan',
  UTILITY: 'Utilitário',
  USED_CAR: 'Carro usado',
  NEW_CAR: 'Carro zero',
};

/** Cor semântica de cada situação, usada nos chips e nos gráficos. */
export const VEHICLE_STATUS_TONE: Record<VehicleStatus, 'ok' | 'warn' | 'muted'> = {
  AVAILABLE: 'ok',
  RESERVED: 'warn',
  SOLD: 'muted',
};

export const OPPORTUNITY_STATUS_TONE: Record<OpportunityStatus, 'info' | 'warn' | 'ok' | 'muted'> = {
  NEW_LEAD: 'info',
  IN_NEGOTIATION: 'warn',
  PROPOSAL_SENT: 'warn',
  SOLD: 'ok',
  LOST: 'muted',
};

/**
 * Acessores por função, em vez de indexar os mapas direto no template.
 *
 * O `*matCellDef="let item"` do Material entrega a linha como `any`, e indexar um
 * `Record<Enum, …>` com `any` é erro sob `strict`. Passando por função, o tipo do parâmetro
 * resolve a chamada e os mapas continuam estritamente tipados.
 */
export const vehicleStatusLabel = (status: VehicleStatus): string => VEHICLE_STATUS_LABEL[status];
export const vehicleStatusTone = (status: VehicleStatus) => VEHICLE_STATUS_TONE[status];

export const opportunityStatusLabel = (status: OpportunityStatus): string =>
  OPPORTUNITY_STATUS_LABEL[status];
export const opportunityStatusTone = (status: OpportunityStatus) =>
  OPPORTUNITY_STATUS_TONE[status];

export const mainInterestLabel = (interest: MainInterest): string => MAIN_INTEREST_LABEL[interest];

export interface SelectOption<T> {
  value: T;
  label: string;
}

function toOptions<T extends string>(
  values: readonly T[],
  labels: Record<T, string>,
): SelectOption<T>[] {
  return values.map((value) => ({ value, label: labels[value] }));
}

export const VEHICLE_STATUS_OPTIONS = toOptions(VEHICLE_STATUSES, VEHICLE_STATUS_LABEL);
export const OPPORTUNITY_STATUS_OPTIONS = toOptions(OPPORTUNITY_STATUSES, OPPORTUNITY_STATUS_LABEL);
export const MAIN_INTEREST_OPTIONS = toOptions(MAIN_INTERESTS, MAIN_INTEREST_LABEL);

/** `11988887777` → `(11) 98888-7777`. A API guarda só dígitos (premissa P-13). */
export function phoneMask(digits: string | null | undefined): string {
  if (!digits) {
    return '';
  }
  const value = digits.replace(/\D/g, '');
  if (value.length === 11) {
    return `(${value.slice(0, 2)}) ${value.slice(2, 7)}-${value.slice(7)}`;
  }
  if (value.length === 10) {
    return `(${value.slice(0, 2)}) ${value.slice(2, 6)}-${value.slice(6)}`;
  }
  return digits;
}
