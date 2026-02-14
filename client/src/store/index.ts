import { configureStore } from '@reduxjs/toolkit';
import authReducer from './authSlice';
import entityReducer from './entitySlice';
import fieldReducer from './fieldSlice';
import recordReducer from './recordSlice';
import viewReducer from './viewSlice';
import searchReducer from './searchSlice';
// E-commerce reducers
import cartReducer from './ecommerce/cartSlice';
import checkoutReducer from './ecommerce/checkoutSlice';
import productReducer from './ecommerce/productSlice';

export const store = configureStore({
  reducer: {
    auth: authReducer,
    entities: entityReducer,
    fields: fieldReducer,
    records: recordReducer,
    views: viewReducer,
    search: searchReducer,
    // E-commerce
    cart: cartReducer,
    checkout: checkoutReducer,
    product: productReducer,
  },
});

export type RootState = ReturnType<typeof store.getState>;
export type AppDispatch = typeof store.dispatch;
