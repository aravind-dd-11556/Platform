// E-Commerce Types - Barrel Export

export * from './product';
export * from './cart';
export * from './order';
export * from './customer';

// Common types
export interface PaginationParams {
  page: number;
  pageSize: number;
  sortBy?: string;
  sortDir?: 'asc' | 'desc';
}

export interface ApiError {
  code: string;
  message: string;
  field?: string;
  details?: any;
}
