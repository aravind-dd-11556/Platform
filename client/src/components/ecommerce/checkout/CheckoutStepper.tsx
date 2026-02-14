import React from 'react';
import { Stepper, Step, StepLabel, Box } from '@mui/material';

const STEPS = ['Cart Review', 'Shipping', 'Payment', 'Confirm'];

interface CheckoutStepperProps {
  activeStep: number;
}

const CheckoutStepper: React.FC<CheckoutStepperProps> = ({ activeStep }) => (
  <Box sx={{ mb: 4 }}>
    <Stepper activeStep={activeStep} alternativeLabel>
      {STEPS.map((label) => (
        <Step key={label}>
          <StepLabel>{label}</StepLabel>
        </Step>
      ))}
    </Stepper>
  </Box>
);

export default CheckoutStepper;
