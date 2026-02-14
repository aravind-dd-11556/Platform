// E-Commerce Cart Types

import { Product } from './product';

export interface Cart {
  id: number;
  customerId?: number;
  sessionId?: string;
  isActive: boolean;
  expiresAt?: string;
  items: CartItem[];

  // Computed fields
  subtotal: number;
  itemCount: number;

  // System fields
  status: string;
  createdAt: string;
  updatedAt: string;
}

export interface CartItem {
  id: number;
  cartId: number;
  product: Product;
  productId: number;
  quantity: number;
  addedAt?: string;

  // Computed fields
  lineTotal: number;

  // System fields
  status: string;
  createdAt: string;
  updatedAt: string;
}

export interface AddToCartRequest {
  productId: number;
  quantity: number;
}

export interface UpdateCartItemRequest {
  cartItemId: number;
  quantity: number;
}

export interface CartSummary {
  subtotal: number;
  tax: number;
  shipping: number;
  discount: number;
  total: number;
  itemCount: number;
}
