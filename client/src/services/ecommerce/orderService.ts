// Order Service - API calls for orders

import api from '../api';
import { Order, OrderListResponse, CreateOrderRequest, Cart } from '@/types/ecommerce';
import { cartService } from './cartService';

const ORDER_ENTITY_ID = 15; // From ecommerce-entity-ids.env
const ORDER_ITEM_ENTITY_ID = 16; // From ecommerce-entity-ids.env

export const orderService = {
  /**
   * Create a new order from cart
   */
  async createOrder(request: CreateOrderRequest): Promise<Order> {
    // Get cart items
    const cart = await cartService.getCart();
    if (!cart || cart.items.length === 0) {
      throw new Error('Cart is empty');
    }

    // Calculate totals
    const subtotal = cart.subtotal;
    const taxAmount = subtotal * 0.08; // 8% tax (would be calculated based on address)
    const shippingAmount = subtotal > 50 ? 0 : 9.99; // Free shipping over $50
    const totalAmount = subtotal + taxAmount + shippingAmount;

    // Create order
    const orderData = {
      customer: request.customerId,
      order_status: 'Pending',
      payment_status: 'Pending',
      fulfillment_status: 'Unfulfilled',
      subtotal_amount: subtotal,
      tax_amount: taxAmount,
      shipping_amount: shippingAmount,
      discount_amount: 0,
      total_amount: totalAmount,
      currency: 'USD',
      shipping_address_line1: request.shippingAddress.addressLine1,
      shipping_address_line2: request.shippingAddress.addressLine2 || '',
      shipping_city: request.shippingAddress.city,
      shipping_state: request.shippingAddress.state,
      shipping_zip_code: request.shippingAddress.zipCode,
      shipping_country: request.shippingAddress.country,
      billing_address_line1: request.billingAddress.addressLine1,
      billing_address_line2: request.billingAddress.addressLine2 || '',
      billing_city: request.billingAddress.city,
      billing_state: request.billingAddress.state,
      billing_zip_code: request.billingAddress.zipCode,
      billing_country: request.billingAddress.country,
      notes: request.notes || '',
      ordered_at: new Date().toISOString(),
    };

    const orderResponse = await api.post(`/records/${ORDER_ENTITY_ID}`, orderData);
    const order = orderResponse.data.data;

    // Create order items
    await Promise.all(
      cart.items.map((item: any) =>
        api.post(`/records/${ORDER_ITEM_ENTITY_ID}`, {
          order: order.id,
          product: item.productId,
          product_name: item.product.name,
          quantity: item.quantity,
          unit_price: item.product.price,
          discount_amount: 0,
          tax_amount: item.product.price * item.quantity * 0.08,
          line_total: item.product.price * item.quantity,
        })
      )
    );

    // Clear cart after order creation
    await cartService.clearCart(cart.id);

    // Fetch complete order with items
    return orderService.getOrder(order.id);
  },

  /**
   * Get a single order by ID
   */
  async getOrder(id: number): Promise<Order> {
    const response = await api.get(`/records/${ORDER_ENTITY_ID}/${id}`);
    const order = response.data.data;

    // Get order items
    const itemsResponse = await api.get(`/records/${ORDER_ITEM_ENTITY_ID}`, {
      params: {
        filter: JSON.stringify({
          operator: 'AND',
          conditions: [{ field: 'order', operator: 'EQUALS', value: id }],
        }),
      },
    });

    order.items = itemsResponse.data.data || [];
    return order;
  },

  /**
   * Get orders for current user
   */
  async getOrders(
    customerId: number,
    page = 0,
    pageSize = 10
  ): Promise<OrderListResponse> {
    const response = await api.get(`/records/${ORDER_ENTITY_ID}`, {
      params: {
        page,
        size: pageSize,
        sortBy: 'ordered_at',
        sortDir: 'desc',
        filter: JSON.stringify({
          operator: 'AND',
          conditions: [{ field: 'customer', operator: 'EQUALS', value: customerId }],
        }),
      },
    });

    return {
      orders: response.data.data || [],
      totalCount: response.data.metadata?.pagination?.total || 0,
      page,
      pageSize,
      hasMore: response.data.metadata?.pagination?.hasMore || false,
    };
  },

  /**
   * Admin: Get all orders with optional filters
   */
  async getAllOrders(
    page = 0,
    pageSize = 20,
    status?: string
  ): Promise<OrderListResponse> {
    const params: any = {
      page,
      size: pageSize,
      sortBy: 'ordered_at',
      sortDir: 'desc',
    };

    if (status) {
      params.filter = JSON.stringify({
        operator: 'AND',
        conditions: [{ field: 'order_status', operator: 'EQUALS', value: status }],
      });
    }

    const response = await api.get(`/records/${ORDER_ENTITY_ID}`, { params });

    return {
      orders: response.data.data || [],
      totalCount: response.data.metadata?.pagination?.total || 0,
      page,
      pageSize,
      hasMore: response.data.metadata?.pagination?.hasMore || false,
    };
  },

  /**
   * Admin: Update order status
   */
  async updateOrderStatus(
    orderId: number,
    status: string,
    statusType: 'order_status' | 'payment_status' | 'fulfillment_status'
  ): Promise<Order> {
    const updates: any = {};
    updates[statusType] = status;

    // Add timestamp fields based on status
    if (statusType === 'payment_status' && status === 'Paid') {
      updates.paid_at = new Date().toISOString();
    } else if (statusType === 'fulfillment_status' && status === 'Fulfilled') {
      updates.shipped_at = new Date().toISOString();
    } else if (statusType === 'order_status' && status === 'Delivered') {
      updates.delivered_at = new Date().toISOString();
    } else if (statusType === 'order_status' && status === 'Cancelled') {
      updates.cancelled_at = new Date().toISOString();
    }

    const response = await api.put(`/records/${ORDER_ENTITY_ID}/${orderId}`, updates);
    return response.data.data;
  },

  /**
   * Get orders for the currently authenticated user (uses record-level security)
   */
  async getMyOrders(page = 0, pageSize = 10): Promise<OrderListResponse> {
    const response = await api.get(`/records/${ORDER_ENTITY_ID}`, {
      params: {
        page,
        size: pageSize,
        sortBy: 'ordered_at',
        sortDir: 'desc',
      },
    });
    return {
      orders: response.data.data || [],
      totalCount: response.data.metadata?.pagination?.total || 0,
      page,
      pageSize,
      hasMore: response.data.metadata?.pagination?.hasMore || false,
    };
  },

  /**
   * Cancel an order
   */
  async cancelOrder(orderId: number): Promise<Order> {
    return orderService.updateOrderStatus(orderId, 'Cancelled', 'order_status');
  },
};
