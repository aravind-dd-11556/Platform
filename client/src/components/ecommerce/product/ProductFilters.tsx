// ProductFilters Component

import React, { useState, useEffect } from 'react';
import {
  Box,
  Typography,
  TextField,
  FormGroup,
  FormControlLabel,
  Checkbox,
  Slider,
  Button,
  Paper,
  Divider,
  Accordion,
  AccordionSummary,
  AccordionDetails,
} from '@mui/material';
import { ExpandMore, FilterAlt } from '@mui/icons-material';
import { ProductFilters as IProductFilters } from '@/types/ecommerce';
import { useAppSelector, useAppDispatch } from '@/store/hooks';
import { setFilters, clearFilters, fetchCategories } from '@/store/ecommerce/productSlice';

export const ProductFilters: React.FC = () => {
  const dispatch = useAppDispatch();
  const { filters, categories } = useAppSelector((state) => state.product);

  const [localFilters, setLocalFilters] = useState<IProductFilters>(filters);
  const [priceRange, setPriceRange] = useState<number[]>([0, 1000]);

  useEffect(() => {
    dispatch(fetchCategories());
  }, [dispatch]);

  useEffect(() => {
    setLocalFilters(filters);
  }, [filters]);

  const handlePriceChange = (_event: Event, newValue: number | number[]) => {
    setPriceRange(newValue as number[]);
  };

  const handleApplyFilters = () => {
    dispatch(
      setFilters({
        ...localFilters,
        minPrice: priceRange[0],
        maxPrice: priceRange[1],
      })
    );
  };

  const handleClearFilters = () => {
    setLocalFilters({});
    setPriceRange([0, 1000]);
    dispatch(clearFilters());
  };

  const handleCategoryChange = (categoryId: number) => {
    setLocalFilters((prev) => ({
      ...prev,
      categoryId: prev.categoryId === categoryId ? undefined : categoryId,
    }));
  };

  const handleCheckboxChange = (field: keyof IProductFilters) => {
    setLocalFilters((prev) => ({
      ...prev,
      [field]: !prev[field],
    }));
  };

  return (
    <Paper sx={{ p: 2 }}>
      <Box sx={{ display: 'flex', alignItems: 'center', mb: 2 }}>
        <FilterAlt sx={{ mr: 1 }} />
        <Typography variant="h6">Filters</Typography>
      </Box>

      <Divider sx={{ mb: 2 }} />

      {/* Categories */}
      <Accordion defaultExpanded>
        <AccordionSummary expandIcon={<ExpandMore />}>
          <Typography>Categories</Typography>
        </AccordionSummary>
        <AccordionDetails>
          <FormGroup>
            {categories.length === 0 ? (
              <Typography variant="body2" color="text.secondary">
                No categories found.
              </Typography>
            ) : (
              categories.slice(0, 10).map((category) => (
                <FormControlLabel
                  key={category.id}
                  control={
                    <Checkbox
                      checked={localFilters.categoryId === category.id}
                      onChange={() => handleCategoryChange(category.id)}
                    />
                  }
                  label={category.name}
                />
              ))
            )}
          </FormGroup>
        </AccordionDetails>
      </Accordion>

      {/* Price Range */}
      <Accordion defaultExpanded>
        <AccordionSummary expandIcon={<ExpandMore />}>
          <Typography>Price Range</Typography>
        </AccordionSummary>
        <AccordionDetails>
          <Box sx={{ px: 1 }}>
            <Slider
              value={priceRange}
              onChange={handlePriceChange}
              valueLabelDisplay="auto"
              min={0}
              max={1000}
              marks={[
                { value: 0, label: '$0' },
                { value: 500, label: '$500' },
                { value: 1000, label: '$1000' },
              ]}
            />
            <Box sx={{ display: 'flex', justifyContent: 'space-between', mt: 1 }}>
              <TextField
                size="small"
                label="Min"
                value={priceRange[0]}
                type="number"
                sx={{ width: '48%' }}
                InputProps={{ readOnly: true }}
              />
              <TextField
                size="small"
                label="Max"
                value={priceRange[1]}
                type="number"
                sx={{ width: '48%' }}
                InputProps={{ readOnly: true }}
              />
            </Box>
          </Box>
        </AccordionDetails>
      </Accordion>

      {/* Availability */}
      <Accordion defaultExpanded>
        <AccordionSummary expandIcon={<ExpandMore />}>
          <Typography>Availability</Typography>
        </AccordionSummary>
        <AccordionDetails>
          <FormGroup>
            <FormControlLabel
              control={
                <Checkbox
                  checked={localFilters.inStock || false}
                  onChange={() => handleCheckboxChange('inStock')}
                />
              }
              label="In Stock Only"
            />
            <FormControlLabel
              control={
                <Checkbox
                  checked={localFilters.isFeatured || false}
                  onChange={() => handleCheckboxChange('isFeatured')}
                />
              }
              label="Featured Products"
            />
          </FormGroup>
        </AccordionDetails>
      </Accordion>

      {/* Action Buttons */}
      <Box sx={{ display: 'flex', gap: 1, mt: 2 }}>
        <Button variant="contained" fullWidth onClick={handleApplyFilters}>
          Apply Filters
        </Button>
        <Button variant="outlined" onClick={handleClearFilters}>
          Clear
        </Button>
      </Box>
    </Paper>
  );
};
