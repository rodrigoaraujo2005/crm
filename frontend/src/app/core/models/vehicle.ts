export type VehicleStatus = 'AVAILABLE' | 'RESERVED' | 'SOLD';

export const VEHICLE_STATUSES: readonly VehicleStatus[] = ['AVAILABLE', 'RESERVED', 'SOLD'] as const;

export interface Vehicle {
  id: string;
  brand: string;
  model: string;
  modelYear: number;
  price: number;
  color: string;
  mileage: number;
  status: VehicleStatus;
  createdAt: string;
  updatedAt: string;
}

/** Resumo do veículo embutido em uma oportunidade. */
export interface VehicleSummary {
  id: string;
  brand: string;
  model: string;
  modelYear: number;
  status: VehicleStatus;
}

export interface VehicleRequest {
  brand: string;
  model: string;
  modelYear: number;
  price: number;
  color: string;
  mileage: number;
  status: VehicleStatus;
}

export interface VehicleFilter {
  q?: string | null;
  brand?: string | null;
  status?: VehicleStatus | null;
  yearMin?: number | null;
  yearMax?: number | null;
  priceMin?: number | null;
  priceMax?: number | null;
}
