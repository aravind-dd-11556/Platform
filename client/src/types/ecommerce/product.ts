// E-Commerce Product Types

export interface Product {
  id: number;
  sku: string;
  name: string;
  description?: string;
  price: number;
  compareAtPrice?: number;
  cost?: number; // Hidden from CUSTOMER role
  stockQuantity: number;
  lowStockThreshold?: number;
  weight?: number;
  category?: Category;
  categoryId?: number;
  brand?: string;
  tags?: string;
  isFeatured: boolean;
  isActive: boolean;
  seoTitle?: string;
  seoDescription?: string;
  slug?: string;
  imageUrl?: string;
  images?: string[];

  // System fields
  status: string;
  createdAt: string;
  updatedAt: string;
  createdBy?: number;
  updatedBy?: number;
}

export interface Category {
  id: number;
  name: string;
  description?: string;
  slug?: string;
  parentCategory?: Category;
  parentCategoryId?: number;
  imageUrl?: string;
  displayOrder?: number;
  isActive: boolean;

  // System fields
  status: string;
  createdAt: string;
  updatedAt: string;
}

export interface ProductFilters {
  categoryId?: number;
  minPrice?: number;
  maxPrice?: number;
  brand?: string;
  inStock?: boolean;
  isFeatured?: boolean;
  searchQuery?: string;
}

export interface ProductListResponse {
  products: Product[];
  totalCount: number;
  page: number;
  pageSize: number;
  hasMore: boolean;
}
