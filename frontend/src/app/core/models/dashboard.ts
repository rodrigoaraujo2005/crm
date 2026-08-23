import { MainInterest } from './customer';
import { OpportunityStatus } from './opportunity';
import { VehicleStatus } from './vehicle';

/**
 * Resposta de `GET /api/v1/dashboard/summary`.
 *
 * A API garante que os mapas trazem todas as chaves do enum, inclusive as zeradas — a tela não
 * precisa tratar ausência.
 */
export interface DashboardSummary {
  totalVehicles: number;
  totalCustomers: number;
  totalOpportunities: number;
  vehiclesByStatus: Record<VehicleStatus, number>;
  opportunitiesByStatus: Record<OpportunityStatus, number>;
  customersByMainInterest: Record<MainInterest, number>;
  openPipelineValue: number;
}
