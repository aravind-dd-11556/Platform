// Cart Service - API calls for shopping cart

import api from '../api';
import { Cart, CartItem, AddToCartRequest, UpdateCartItemRequest } from '@/types/ecommerce';

const CART_ENTITY_ID = 17; // From ecommerce-entity-ids.env
const CART_ITEM_ENTITY_ID = 18; // From ecommerce-entity-ids.env

export const cartService = {
  /**
   * Get the current user's active cart
   */
  async getCart(): Promise<Cart | null> {
    try {
      // Get all carts for current user where isActive = true
      const response = await api.get(`/records/${CART_ENTITY_ID}`, {
        params: {
          filter: JSON.stringify({
            operator: 'AND',
            conditions: [{ field: 'is_active', operator: 'EQUALS', value: true }],
          }),
        },
      });

      const carts = response.data.data || [];
      if (carts.length === 0) {
        return null;
      }

      const cart = carts[0];

      // Get cart items
      const itemsResponse = await api.get(`/records/${CART_ITEM_ENTITY_ID}`, {
        params: {
          filter: JSON.stringify({
            operator: 'AND',
            conditions: [{ field: 'cart', operator: 'EQUALS', value: cart.id }],
          }),
        },
      });

      cart.items = itemsResponse.data.data || [];

      // Calculate subtotal and item count
      cart.subtotal = cart.items.reduce(
        (sum: number, item: CartItem) => sum + item.product.price * item.quantity,
        0
      );
      cart.itemCount = cart.items.reduce((sum: number, item: CartItem) => sum + item.quantity, 0);

      return cart;
    } catch (error) {
      console.error('Error fetching cart:', error);
      return null;
    }
  },

  /**
   * Create a new cart for the current user
   */
  async createCart(customerId?: number): Promise<Cart> {
    const cartData: any = {
      is_active: true,
      expires_at: new Date(Date.now() + 7 * 24 * 60 * 60 * 1000).toISOString(), // 7 days
    };

    if (customerId) {
      cartData.customer = customerId;
    }

    const response = await api.post(`/records/${CART_ENTITY_ID}`, cartData);
    const cart = response.data.data;
    cart.items = [];
    cart.subtotal = 0;
    cart.itemCount = 0;
    return cart;
  },

  /**
   * Add a product to cart
   */
  async addItem(request: AddToCartRequest): Promise<Cart> {
    // Get or create cart
    let cart = await cartService.getCart();
    if (!cart) {
      cart = await cartService.createCart();
    }

    // Check if item already exists in cart
    const existingItem = cart.items.find(
      (item: CartItem) => item.productId === request.productId
    );

    if (existingItem) {
      // Update quantity
      await cartService.updateItemQuantity({
        cartItemId: existingItem.id,
        quantity: existingItem.quantity + request.quantity,
      });
    } else {
      // Add new item
      await api.post(`/records/${CART_ITEM_ENTITY_ID}`, {
        cart: cart.id,
        product: request.productId,
        quantity: request.quantity,
        added_at: new Date().toISOString(),
      });
    }

    // Fetch updated cart
    return (await cartService.getCart())!;
  },

  /**
   * Update cart item quantity
   */
  async updateItemQuantity(request: UpdateCartItemRequest): Promise<Cart> {
    if (request.quantity <= 0) {
      await cartService.removeItem(request.cartItemId);
    } else {
      await api.put(`/records/${CART_ITEM_ENTITY_ID}/${request.cartItemId}`, {
        quantity: request.quantity,
      });
    }

    return (await cartService.getCart())!;
  },

  /**
   * Remove an item from cart
   */
  async removeItem(cartItemId: number): Promise<Cart> {
    await api.delete(`/records/${CART_ITEM_ENTITY_ID}/${cartItemId}`);
    return (await cartService.getCart())!;
  },

  /**
   * Clear all items from cart
   */
  async clearCart(cartId: number): Promise<void> {
    const cart = await cartService.getCart();
    if (cart) {
      await Promise.all(cart.items.map((item: CartItem) => cartService.removeItem(item.id)));
    }
  },

  /**
   * Get cart item count (for badge display)
   */
  async getCartItemCount(): Promise<number> {
    const cart = await cartService.getCart();
    return cart?.itemCount || 0;
  },
};
