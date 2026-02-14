// CheckoutPage - Multi-step checkout process

import React, { useState, useEffect } from 'react';
import {
  Container,
  Paper,
  Stepper,
  Step,
  StepLabel,
  Box,
  Button,
  Typography,
  TextField,
  Grid,
  Radio,
  RadioGroup,
  FormControlLabel,
  FormControl,
  FormLabel,
} from '@mui/material';
import { useNavigate } from 'react-router-dom';
import { useAppSelector, useAppDispatch } from '@/store/hooks';
import { createOrder, setShippingAddress, setBillingAddress, setPaymentMethod, nextStep, prevStep, resetCheckout } from '@/store/ecommerce/checkoutSlice';
import { Address, PaymentMethod } from '@/types/ecommerce';

const steps = ['Shipping Address', 'Payment', 'Review & Place Order'];

const CheckoutPage: React.FC = () => {
  const navigate = useNavigate();
  const dispatch = useAppDispatch();
  const { currentStep, loading, error, order } = useAppSelector((state) => state.checkout);
  const { cart } = useAppSelector((state) => state.cart);
  const { user } = useAppSelector((state) => state.auth);

  const [shippingForm, setShippingForm] = useState<Address>({
    addressLine1: '',
    addressLine2: '',
    city: '',
    state: '',
    zipCode: '',
    country: 'USA',
  });

  const [paymentType, setPaymentType] = useState<'credit_card' | 'paypal' | 'cash_on_delivery'>('credit_card');

  useEffect(() => {
    if (!cart || cart.items.length === 0) {
      navigate('/store/cart');
    }
  }, [cart, navigate]);

  useEffect(() => {
    if (order) {
      navigate(`/store/orders/${order.id}/confirmation`);
    }
  }, [order, navigate]);

  const handleNext = () => {
    if (currentStep === 0) {
      dispatch(setShippingAddress(shippingForm));
      dispatch(setBillingAddress(shippingForm)); // Use same address for billing
      dispatch(nextStep());
    } else if (currentStep === 1) {
      dispatch(setPaymentMethod({ type: paymentType }));
      dispatch(nextStep());
    } else if (currentStep === 2) {
      // Place order
      dispatch(
        createOrder({
          customerId: user?.id || 0,
          cartId: cart!.id,
          shippingAddress: shippingForm,
          billingAddress: shippingForm,
          paymentMethod: { type: paymentType },
        })
      );
    }
  };

  const handleBack = () => {
    dispatch(prevStep());
  };

  const renderStep = () => {
    switch (currentStep) {
      case 0:
        return (
          <Box>
            <Typography variant="h6" gutterBottom>
              Shipping Address
            </Typography>
            <Grid container spacing={2}>
              <Grid item xs={12}>
                <TextField
                  fullWidth
                  label="Address Line 1"
                  value={shippingForm.addressLine1}
                  onChange={(e) => setShippingForm({ ...shippingForm, addressLine1: e.target.value })}
                  required
                />
              </Grid>
              <Grid item xs={12}>
                <TextField
                  fullWidth
                  label="Address Line 2"
                  value={shippingForm.addressLine2}
                  onChange={(e) => setShippingForm({ ...shippingForm, addressLine2: e.target.value })}
                />
              </Grid>
              <Grid item xs={12} sm={6}>
                <TextField
                  fullWidth
                  label="City"
                  value={shippingForm.city}
                  onChange={(e) => setShippingForm({ ...shippingForm, city: e.target.value })}
                  required
                />
              </Grid>
              <Grid item xs={12} sm={6}>
                <TextField
                  fullWidth
                  label="State"
                  value={shippingForm.state}
                  onChange={(e) => setShippingForm({ ...shippingForm, state: e.target.value })}
                  required
                />
              </Grid>
              <Grid item xs={12} sm={6}>
                <TextField
                  fullWidth
                  label="ZIP Code"
                  value={shippingForm.zipCode}
                  onChange={(e) => setShippingForm({ ...shippingForm, zipCode: e.target.value })}
                  required
                />
              </Grid>
              <Grid item xs={12} sm={6}>
                <TextField
                  fullWidth
                  label="Country"
                  value={shippingForm.country}
                  onChange={(e) => setShippingForm({ ...shippingForm, country: e.target.value })}
                  required
                />
              </Grid>
            </Grid>
          </Box>
        );

      case 1:
        return (
          <Box>
            <Typography variant="h6" gutterBottom>
              Payment Method
            </Typography>
            <FormControl component="fieldset">
              <RadioGroup value={paymentType} onChange={(e) => setPaymentType(e.target.value as any)}>
                <FormControlLabel value="credit_card" control={<Radio />} label="Credit Card" />
                <FormControlLabel value="paypal" control={<Radio />} label="PayPal" />
                <FormControlLabel value="cash_on_delivery" control={<Radio />} label="Cash on Delivery" />
              </RadioGroup>
            </FormControl>
            <Typography variant="caption" color="text.secondary" sx={{ display: 'block', mt: 2 }}>
              Note: Payment processing is simulated for demo purposes
            </Typography>
          </Box>
        );

      case 2:
        return (
          <Box>
            <Typography variant="h6" gutterBottom>
              Order Summary
            </Typography>
            <Paper variant="outlined" sx={{ p: 2, mb: 2 }}>
              <Typography variant="subtitle2">Shipping To:</Typography>
              <Typography variant="body2">
                {shippingForm.addressLine1}, {shippingForm.city}, {shippingForm.state} {shippingForm.zipCode}
              </Typography>
            </Paper>
            <Paper variant="outlined" sx={{ p: 2, mb: 2 }}>
              <Typography variant="subtitle2">Payment Method:</Typography>
              <Typography variant="body2">{paymentType.replace('_', ' ').toUpperCase()}</Typography>
            </Paper>
            <Paper variant="outlined" sx={{ p: 2 }}>
              <Typography variant="subtitle2">Items ({cart?.itemCount || 0}):</Typography>
              <Typography variant="h6" color="primary">
                Total: ${cart?.subtotal.toFixed(2) || '0.00'}
              </Typography>
            </Paper>
          </Box>
        );

      default:
        return null;
    }
  };

  return (
    <Container maxWidth="md" sx={{ py: 4 }}>
      <Typography variant="h4" gutterBottom>
        Checkout
      </Typography>

      <Paper sx={{ p: 3, mt: 3 }}>
        <Stepper activeStep={currentStep} sx={{ mb: 4 }}>
          {steps.map((label) => (
            <Step key={label}>
              <StepLabel>{label}</StepLabel>
            </Step>
          ))}
        </Stepper>

        {renderStep()}

        {error && (
          <Typography color="error" sx={{ mt: 2 }}>
            {error}
          </Typography>
        )}

        <Box sx={{ display: 'flex', justifyContent: 'space-between', mt: 4 }}>
          <Button onClick={handleBack} disabled={currentStep === 0 || loading}>
            Back
          </Button>
          <Button variant="contained" onClick={handleNext} disabled={loading}>
            {loading ? 'Processing...' : currentStep === steps.length - 1 ? 'Place Order' : 'Next'}
          </Button>
        </Box>
      </Paper>
    </Container>
  );
};

export default CheckoutPage;
