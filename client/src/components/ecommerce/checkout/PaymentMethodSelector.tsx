import React from 'react';
import {
  Box, Typography, RadioGroup, FormControlLabel, Radio, Paper,
} from '@mui/material';
import { CreditCard, AccountBalance } from '@mui/icons-material';
import { PaymentMethod } from '@/types/ecommerce/order';

interface PaymentMethodSelectorProps {
  value: PaymentMethod['type'];
  onChange: (method: PaymentMethod['type']) => void;
}

const METHODS: Array<{ value: PaymentMethod['type']; label: string; icon: React.ReactNode }> = [
  { value: 'credit_card', label: 'Credit / Debit Card', icon: <CreditCard /> },
  { value: 'paypal', label: 'PayPal', icon: <AccountBalance /> },
  { value: 'cash_on_delivery', label: 'Cash on Delivery', icon: <AccountBalance /> },
];

const PaymentMethodSelector: React.FC<PaymentMethodSelectorProps> = ({ value, onChange }) => (
  <Box>
    <Typography variant="subtitle1" fontWeight="bold" mb={2}>Payment Method</Typography>
    <RadioGroup value={value} onChange={(e) => onChange(e.target.value as PaymentMethod['type'])}>
      {METHODS.map((m) => (
        <Paper
          key={m.value}
          variant={value === m.value ? 'elevation' : 'outlined'}
          elevation={value === m.value ? 3 : 0}
          sx={{ mb: 1, px: 2, borderRadius: 2, border: value === m.value ? '2px solid' : undefined, borderColor: 'primary.main' }}
        >
          <FormControlLabel
            value={m.value}
            control={<Radio />}
            label={
              <Box display="flex" alignItems="center" gap={1} py={1}>
                {m.icon}
                <Typography>{m.label}</Typography>
              </Box>
            }
            sx={{ width: '100%' }}
          />
        </Paper>
      ))}
    </RadioGroup>
  </Box>
);

export default PaymentMethodSelector;
