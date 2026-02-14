// Category Service - API calls for categories

import api from '../api';
import { Category } from '@/types/ecommerce';

const CATEGORY_ENTITY_ID = 12; // From ecommerce-entity-ids.env

const toCamelCase = (snakeCase: string): string => {
  return snakeCase.replace(/_([a-z])/g, (_, letter) => letter.toUpperCase());
};

const fromApiFormat = (apiCategory: any): Category => {
  const category: any = {};
  Object.keys(apiCategory || {}).forEach((key) => {
    const camelKey = toCamelCase(key);
    category[camelKey] = apiCategory[key];
  });

  if (typeof category.parentCategory === 'number') {
    category.parentCategoryId = category.parentCategory;
    category.parentCategory = undefined;
  } else if (category.parentCategory && typeof category.parentCategory === 'object') {
    if (typeof category.parentCategory.id === 'number') {
      category.parentCategoryId = category.parentCategory.id;
    }
  }

  return category as Category;
};

export const categoryService = {
  /**
   * Get all categories
   */
  async getCategories(): Promise<Category[]> {
    const response = await api.get(`/records/${CATEGORY_ENTITY_ID}`, {
      params: {
        page: 0,
        size: 200,
        sortBy: 'sort_order',
        sortDir: 'asc',
      },
    });

    const categories: Category[] = (response.data.data || []).map(fromApiFormat);
    return categories.filter((c) => c.isActive !== false);
  },

  /**
   * Get a single category by ID
   */
  async getCategory(id: number): Promise<Category> {
    const response = await api.get(`/records/${CATEGORY_ENTITY_ID}/${id}`);
    return fromApiFormat(response.data.data);
  },

  /**
   * Get top-level categories (no parent)
   */
  async getRootCategories(): Promise<Category[]> {
    const categories = await categoryService.getCategories();
    return categories.filter((c) => !c.parentCategoryId);
  },

  /**
   * Get child categories of a parent
   */
  async getSubCategories(parentId: number): Promise<Category[]> {
    const categories = await categoryService.getCategories();
    return categories.filter((c) => c.parentCategoryId === parentId);
  },

  /**
   * Admin: Create a new category
   */
  async createCategory(category: Partial<Category>): Promise<Category> {
    const response = await api.post(`/records/${CATEGORY_ENTITY_ID}`, category);
    return response.data.data;
  },

  /**
   * Admin: Update a category
   */
  async updateCategory(id: number, updates: Partial<Category>): Promise<Category> {
    const response = await api.put(`/records/${CATEGORY_ENTITY_ID}/${id}`, updates);
    return response.data.data;
  },

  /**
   * Admin: Delete a category (soft delete)
   */
  async deleteCategory(id: number): Promise<void> {
    await api.delete(`/records/${CATEGORY_ENTITY_ID}/${id}`);
  },
};
