export type MainInterest = 'SUV' | 'HATCH' | 'SEDAN' | 'UTILITY' | 'USED_CAR' | 'NEW_CAR';

export const MAIN_INTERESTS: readonly MainInterest[] = [
  'SUV',
  'HATCH',
  'SEDAN',
  'UTILITY',
  'USED_CAR',
  'NEW_CAR',
] as const;

export interface Customer {
  id: string;
  name: string;
  email: string;
  /** Somente dígitos, como persistido pela API. Use `phoneMask` para exibir. */
  phone: string;
  mainInterest: MainInterest;
  createdAt: string;
  updatedAt: string;
}

/** Resumo do cliente embutido em uma oportunidade. */
export interface CustomerSummary {
  id: string;
  name: string;
  email: string;
}

export interface CustomerRequest {
  name: string;
  email: string;
  phone: string;
  mainInterest: MainInterest;
}

export interface CustomerFilter {
  q?: string | null;
  mainInterest?: MainInterest | null;
}
