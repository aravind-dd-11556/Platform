// Checkout Redux Slice

import { createSlice, createAsyncThunk, PayloadAction } from '@reduxjs/toolkit';
import { Order, CreateOrderRequest, Address, PaymentMethod } from '@/types/ecommerce';
import { orderService } from '@/services/ecommerce';

interface CheckoutState {
  currentStep: number;
  shippingAddress: Address | null;
  billingAddress: Address | null;
  paymentMethod: PaymentMethod | null;
  order: Order | null;
  loading: boolean;
  error: string | null;
}

const initialState: CheckoutState = {
  currentStep: 0,
  shippingAddress: null,
  billingAddress: null,
  paymentMethod: null,
  order: null,
  loading: false,
  error: null,
};

// Async thunks
export const createOrder = createAsyncThunk(
  'checkout/createOrder',
  async (request: CreateOrderRequest, { rejectWithValue }) => {
    try {
      return await orderService.createOrder(request);
    } catch (error: any) {
      return rejectWithValue((error as { message?: string })?.message || 'Failed to create order');
    }
  }
);

// Slice
const checkoutSlice = createSlice({
  name: 'checkout',
  initialState,
  reducers: {
    setStep: (state, action: PayloadAction<number>) => {
      state.currentStep = action.payload;
    },
    nextStep: (state) => {
      state.currentStep += 1;
    },
    prevStep: (state) => {
      state.currentStep -= 1;
    },
    setShippingAddress: (state, action: PayloadAction<Address>) => {
      state.shippingAddress = action.payload;
    },
    setBillingAddress: (state, action: PayloadAction<Address>) => {
      state.billingAddress = action.payload;
    },
    setPaymentMethod: (state, action: PayloadAction<PaymentMethod>) => {
      state.paymentMethod = action.payload;
    },
    resetCheckout: (state) => {
      state.currentStep = 0;
      state.shippingAddress = null;
      state.billingAddress = null;
      state.paymentMethod = null;
      state.order = null;
      state.error = null;
    },
  },
  extraReducers: (builder) => {
    builder
      .addCase(createOrder.pending, (state) => {
        state.loading = true;
        state.error = null;
      })
      .addCase(createOrder.fulfilled, (state, action: PayloadAction<Order>) => {
        state.loading = false;
        state.order = action.payload;
        state.currentStep = 3; // Confirmation step
      })
      .addCase(createOrder.rejected, (state, action) => {
        state.loading = false;
        state.error = action.payload as string;
      });
  },
});

export const {
  setStep,
  nextStep,
  prevStep,
  setShippingAddress,
  setBillingAddress,
  setPaymentMethod,
  resetCheckout,
} = checkoutSlice.actions;

export default checkoutSlice.reducer;
