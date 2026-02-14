// E-Commerce Customer Types

export interface Customer {
  id: number;
  userId: number;
  customerType: CustomerType;
  firstName: string;
  lastName: string;
  email: string;
  phone?: string;

  // Default addresses
  defaultShippingAddress?: Address;
  defaultBillingAddress?: Address;

  // Marketing
  marketingOptIn: boolean;
  notes?: string;

  // Computed fields
  totalOrders?: number;
  totalSpent?: number;
  averageOrderValue?: number;

  // System fields
  status: string;
  createdAt: string;
  updatedAt: string;
}

export type CustomerType = 'Retail' | 'Wholesale' | 'VIP';

export interface Address {
  addressLine1: string;
  addressLine2?: string;
  city: string;
  state: string;
  zipCode: string;
  country: string;
}

export interface CustomerProfile extends Customer {
  user: {
    id: number;
    username: string;
    email: string;
  };
}
