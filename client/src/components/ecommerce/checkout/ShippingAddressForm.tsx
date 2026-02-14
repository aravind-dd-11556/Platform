import React from 'react';
import { Grid, TextField, Typography } from '@mui/material';
import { Address } from '@/types/ecommerce/order';

interface ShippingAddressFormProps {
  title?: string;
  values: Partial<Address>;
  onChange: (field: keyof Address, value: string) => void;
  errors?: Partial<Record<keyof Address, string>>;
}

const ShippingAddressForm: React.FC<ShippingAddressFormProps> = ({
  title = 'Shipping Address',
  values,
  onChange,
  errors = {},
}) => {
  const field = (name: keyof Address, label: string, required = false, xs = 12, sm = 6) => (
    <Grid item xs={xs} sm={sm}>
      <TextField
        fullWidth
        label={label}
        value={(values as any)[name] ?? ''}
        onChange={(e) => onChange(name, e.target.value)}
        error={!!errors[name]}
        helperText={errors[name]}
        required={required}
        size="small"
      />
    </Grid>
  );

  return (
    <>
      <Typography variant="subtitle1" fontWeight="bold" mb={2}>{title}</Typography>
      <Grid container spacing={2}>
        {field('addressLine1', 'Address Line 1', true, 12, 12)}
        {field('addressLine2', 'Address Line 2', false, 12, 12)}
        {field('city', 'City', true)}
        {field('state', 'State / Province', true)}
        {field('zipCode', 'ZIP / Postal Code', true)}
        {field('country', 'Country', true)}
      </Grid>
    </>
  );
};

export default ShippingAddressForm;
