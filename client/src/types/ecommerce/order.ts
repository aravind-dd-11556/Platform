// E-Commerce Order Types

import { Product } from './product';
import { Customer } from './customer';

export interface Order {
  id: number;
  orderNumber: string;
  customer: Customer;
  customerId: number;
  orderStatus: OrderStatus;
  paymentStatus: PaymentStatus;
  fulfillmentStatus: FulfillmentStatus;

  // Amounts
  subtotalAmount: number;
  taxAmount: number;
  shippingAmount: number;
  discountAmount: number;
  totalAmount: number;
  currency: string;

  // Shipping address
  shippingAddressLine1: string;
  shippingAddressLine2?: string;
  shippingCity: string;
  shippingState: string;
  shippingZipCode: string;
  shippingCountry: string;

  // Billing address
  billingAddressLine1: string;
  billingAddressLine2?: string;
  billingCity: string;
  billingState: string;
  billingZipCode: string;
  billingCountry: string;

  // Metadata
  notes?: string;
  orderedAt?: string;
  paidAt?: string;
  shippedAt?: string;
  deliveredAt?: string;
  cancelledAt?: string;

  // Order items
  items: OrderItem[];

  // System fields
  status: string;
  createdAt: string;
  updatedAt: string;
  createdBy?: number;
}

export interface OrderItem {
  id: number;
  orderId: number;
  product: Product;
  productId: number;
  productName: string; // Snapshot
  quantity: number;
  unitPrice: number;
  discountAmount: number;
  taxAmount: number;
  lineTotal: number;

  // System fields
  status: string;
  createdAt: string;
  updatedAt: string;
}

export type OrderStatus =
  | 'Pending'
  | 'Processing'
  | 'Shipped'
  | 'Delivered'
  | 'Cancelled'
  | 'Refunded';

export type PaymentStatus =
  | 'Pending'
  | 'Paid'
  | 'Failed'
  | 'Refunded'
  | 'PartiallyRefunded';

export type FulfillmentStatus =
  | 'Unfulfilled'
  | 'PartiallyFulfilled'
  | 'Fulfilled'
  | 'Cancelled';

export interface CreateOrderRequest {
  customerId: number;
  cartId: number;
  shippingAddress: Address;
  billingAddress: Address;
  paymentMethod: PaymentMethod;
  notes?: string;
}

export interface Address {
  addressLine1: string;
  addressLine2?: string;
  city: string;
  state: string;
  zipCode: string;
  country: string;
}

export interface PaymentMethod {
  type: 'credit_card' | 'paypal' | 'cash_on_delivery';
  cardLast4?: string;
  cardBrand?: string;
}

export interface OrderListResponse {
  orders: Order[];
  totalCount: number;
  page: number;
  pageSize: number;
  hasMore: boolean;
}
