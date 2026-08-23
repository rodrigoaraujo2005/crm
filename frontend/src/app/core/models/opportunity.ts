import { CustomerSummary } from './customer';
import { VehicleSummary } from './vehicle';

export type OpportunityStatus = 'NEW_LEAD' | 'IN_NEGOTIATION' | 'PROPOSAL_SENT' | 'SOLD' | 'LOST';

/** Ordem do funil — usada nas colunas do quadro e na ordenação dos gráficos. */
export const OPPORTUNITY_STATUSES: readonly OpportunityStatus[] = [
  'NEW_LEAD',
  'IN_NEGOTIATION',
  'PROPOSAL_SENT',
  'SOLD',
  'LOST',
] as const;

export interface Opportunity {
  id: string;
  customer: CustomerSummary;
  vehicle: VehicleSummary;
  status: OpportunityStatus;
  proposedValue: number;
  notes: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface OpportunityRequest {
  customerId: string;
  vehicleId: string;
  status: OpportunityStatus;
  proposedValue: number;
  notes?: string | null;
}

export interface OpportunityFilter {
  q?: string | null;
  status?: OpportunityStatus | null;
  customerId?: string | null;
  vehicleId?: string | null;
  valueMin?: number | null;
  valueMax?: number | null;
}
