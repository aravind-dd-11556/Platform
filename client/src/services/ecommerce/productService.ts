// Product Service - API calls for products

import api from '../api';
import { Product, ProductFilters, ProductListResponse } from '@/types/ecommerce';

const PRODUCT_ENTITY_ID = 13; // From ecommerce-entity-ids.env

export const productService = {
  /**
   * Get all products with optional filters
   */
  async getProducts(
    page = 0,
    pageSize = 20,
    filters?: ProductFilters
  ): Promise<ProductListResponse> {
    const params: any = {
      page,
      size: pageSize,
      sortBy: 'name',
      sortDir: 'asc',
    };

    // Build filter string if filters provided
    if (filters) {
      const conditions: any[] = [];

      if (filters.categoryId) {
        conditions.push({
          field: 'category',
          operator: 'EQUALS',
          value: filters.categoryId,
        });
      }

      if (filters.minPrice !== undefined) {
        conditions.push({
          field: 'price',
          operator: 'GREATER_THAN_OR_EQUAL',
          value: filters.minPrice,
        });
      }

      if (filters.maxPrice !== undefined) {
        conditions.push({
          field: 'price',
          operator: 'LESS_THAN_OR_EQUAL',
          value: filters.maxPrice,
        });
      }

      if (filters.brand) {
        conditions.push({
          field: 'brand',
          operator: 'EQUALS',
          value: filters.brand,
        });
      }

      if (filters.inStock) {
        conditions.push({
          field: 'stock_quantity',
          operator: 'GREATER_THAN',
          value: 0,
        });
      }

      if (filters.isFeatured) {
        conditions.push({
          field: 'is_featured',
          operator: 'EQUALS',
          value: true,
        });
      }

      if (filters.searchQuery) {
        // Use platform's search endpoint
        const searchResponse = await api.get('/search/global', {
          params: { query: filters.searchQuery, entityId: PRODUCT_ENTITY_ID },
        });
        return {
          products: searchResponse.data.data || [],
          totalCount: searchResponse.data.data?.length || 0,
          page,
          pageSize,
          hasMore: false,
        };
      }

      if (conditions.length > 0) {
        params.filter = JSON.stringify({
          operator: 'AND',
          conditions,
        });
      }
    }

    const response = await api.get(`/records/${PRODUCT_ENTITY_ID}`, { params });

    return {
      products: response.data.data || [],
      totalCount: response.data.metadata?.pagination?.total || 0,
      page,
      pageSize,
      hasMore: response.data.metadata?.pagination?.hasMore || false,
    };
  },

  /**
   * Get a single product by ID
   */
  async getProduct(id: number): Promise<Product> {
    const response = await api.get(`/records/${PRODUCT_ENTITY_ID}/${id}`);
    return response.data.data;
  },

  /**
   * Get featured products
   */
  async getFeaturedProducts(limit = 8): Promise<Product[]> {
    const response = await productService.getProducts(0, limit, {
      isFeatured: true,
      inStock: true,
    });
    return response.products;
  },

  /**
   * Search products by name or SKU
   */
  async searchProducts(query: string, page = 0, pageSize = 20): Promise<ProductListResponse> {
    return productService.getProducts(page, pageSize, { searchQuery: query });
  },

  /**
   * Get products by category
   */
  async getProductsByCategory(
    categoryId: number,
    page = 0,
    pageSize = 20
  ): Promise<ProductListResponse> {
    return productService.getProducts(page, pageSize, { categoryId });
  },

  /**
   * Admin: Create a new product
   */
  async createProduct(product: Partial<Product>): Promise<Product> {
    const response = await api.post(`/records/${PRODUCT_ENTITY_ID}`, product);
    return response.data.data;
  },

  /**
   * Admin: Update a product
   */
  async updateProduct(id: number, updates: Partial<Product>): Promise<Product> {
    const response = await api.put(`/records/${PRODUCT_ENTITY_ID}/${id}`, updates);
    return response.data.data;
  },

  /**
   * Admin: Delete a product (soft delete)
   */
  async deleteProduct(id: number): Promise<void> {
    await api.delete(`/records/${PRODUCT_ENTITY_ID}/${id}`);
  },

  /**
   * Admin: Bulk update stock quantities
   */
  async bulkUpdateStock(updates: Array<{ id: number; stockQuantity: number }>): Promise<void> {
    await Promise.all(
      updates.map((update) =>
        productService.updateProduct(update.id, {
          stockQuantity: update.stockQuantity,
        })
      )
    );
  },
};
