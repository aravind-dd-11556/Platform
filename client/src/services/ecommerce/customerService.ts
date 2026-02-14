// Customer Service - API calls for customers

import api from '../api';
import { Customer, CustomerProfile } from '@/types/ecommerce';

const CUSTOMER_ENTITY_ID = 14; // From ecommerce-entity-ids.env

export const customerService = {
  /**
   * Get customer profile for current user
   */
  async getCurrentCustomer(userId: number): Promise<Customer | null> {
    try {
      const response = await api.get(`/records/${CUSTOMER_ENTITY_ID}`, {
        params: {
          filter: JSON.stringify({
            operator: 'AND',
            conditions: [{ field: 'user_id', operator: 'EQUALS', value: userId }],
          }),
        },
      });

      const customers = response.data.data || [];
      return customers.length > 0 ? customers[0] : null;
    } catch (error) {
      console.error('Error fetching customer:', error);
      return null;
    }
  },

  /**
   * Create a customer profile for a user
   */
  async createCustomer(customer: Partial<Customer>): Promise<Customer> {
    const response = await api.post(`/records/${CUSTOMER_ENTITY_ID}`, customer);
    return response.data.data;
  },

  /**
   * Update customer profile
   */
  async updateCustomer(id: number, updates: Partial<Customer>): Promise<Customer> {
    const response = await api.put(`/records/${CUSTOMER_ENTITY_ID}/${id}`, updates);
    return response.data.data;
  },

  /**
   * Get a single customer by ID
   */
  async getCustomer(id: number): Promise<Customer> {
    const response = await api.get(`/records/${CUSTOMER_ENTITY_ID}/${id}`);
    return response.data.data;
  },

  /**
   * Admin: Get all customers with pagination
   */
  async getAllCustomers(
    page = 0,
    pageSize = 20
  ): Promise<{ customers: Customer[]; totalCount: number }> {
    const response = await api.get(`/records/${CUSTOMER_ENTITY_ID}`, {
      params: {
        page,
        size: pageSize,
        sortBy: 'created_at',
        sortDir: 'desc',
      },
    });

    return {
      customers: response.data.data || [],
      totalCount: response.data.metadata?.pagination?.total || 0,
    };
  },

  /**
   * Admin: Search customers by name or email
   */
  async searchCustomers(query: string): Promise<Customer[]> {
    const response = await api.get('/search/global', {
      params: {
        query,
        entityId: CUSTOMER_ENTITY_ID,
      },
    });

    return response.data.data || [];
  },
};
