import { useState, useRef, useEffect, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Box,
  Chip,
  ClickAwayListener,
  CircularProgress,
  InputAdornment,
  List,
  ListItemButton,
  ListItemText,
  Paper,
  Popper,
  TextField,
  Typography,
} from '@mui/material';
import { Search as SearchIcon } from '@mui/icons-material';
import { useAppDispatch, useAppSelector } from '@/store/hooks';
import { performSearch, clearSearch, setQuery } from '@/store/searchSlice';

export default function GlobalSearchBar() {
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const { results, loading, query } = useAppSelector((state) => state.search);

  const [inputValue, setInputValue] = useState('');
  const [open, setOpen] = useState(false);
  const anchorRef = useRef<HTMLDivElement>(null);
  const debounceRef = useRef<ReturnType<typeof setTimeout>>();

  const handleSearch = useCallback(
    (value: string) => {
      if (value.trim().length >= 2) {
        dispatch(setQuery(value));
        dispatch(performSearch({ query: value, size: 8 }));
        setOpen(true);
      } else {
        dispatch(clearSearch());
        setOpen(false);
      }
    },
    [dispatch]
  );

  const handleChange = (value: string) => {
    setInputValue(value);
    if (debounceRef.current) clearTimeout(debounceRef.current);
    debounceRef.current = setTimeout(() => handleSearch(value), 300);
  };

  const handleKeyDown = (e: React.KeyboardEvent) => {
    if (e.key === 'Escape') {
      setOpen(false);
    } else if (e.key === 'Enter' && inputValue.trim()) {
      setOpen(false);
      navigate(`/search?q=${encodeURIComponent(inputValue.trim())}`);
    }
  };

  const handleResultClick = (entityId: number, recordId: number) => {
    setOpen(false);
    navigate(`/entities/${entityId}/records/${recordId}`);
  };

  const handleViewAll = () => {
    setOpen(false);
    navigate(`/search?q=${encodeURIComponent(inputValue.trim())}`);
  };

  useEffect(() => {
    return () => {
      if (debounceRef.current) clearTimeout(debounceRef.current);
    };
  }, []);

  // Group results by entity
  const grouped = results.reduce<Record<string, typeof results>>((acc, item) => {
    const key = item.entityName || `Entity ${item.entityId}`;
    if (!acc[key]) acc[key] = [];
    acc[key].push(item);
    return acc;
  }, {});

  return (
    <ClickAwayListener onClickAway={() => setOpen(false)}>
      <Box ref={anchorRef} sx={{ position: 'relative', mx: 2, flexGrow: 1, maxWidth: 400 }}>
        <TextField
          size="small"
          placeholder="Search records..."
          value={inputValue}
          onChange={(e) => handleChange(e.target.value)}
          onKeyDown={handleKeyDown}
          onFocus={() => {
            if (results.length > 0) setOpen(true);
          }}
          fullWidth
          InputProps={{
            startAdornment: (
              <InputAdornment position="start">
                <SearchIcon sx={{ color: 'rgba(255,255,255,0.7)' }} fontSize="small" />
              </InputAdornment>
            ),
            endAdornment: loading ? (
              <InputAdornment position="end">
                <CircularProgress size={16} sx={{ color: 'rgba(255,255,255,0.7)' }} />
              </InputAdornment>
            ) : undefined,
            sx: {
              bgcolor: 'rgba(255,255,255,0.15)',
              borderRadius: 1,
              color: 'white',
              '& .MuiOutlinedInput-notchedOutline': { border: 'none' },
              '&::placeholder': { color: 'rgba(255,255,255,0.7)' },
              height: 36,
            },
          }}
        />

        <Popper
          open={open && (results.length > 0 || (query.length >= 2 && !loading))}
          anchorEl={anchorRef.current}
          placement="bottom-start"
          style={{ zIndex: 1300, width: anchorRef.current?.offsetWidth || 400 }}
        >
          <Paper elevation={8} sx={{ mt: 0.5, maxHeight: 400, overflow: 'auto' }}>
            {results.length === 0 && query.length >= 2 && !loading ? (
              <Box sx={{ p: 2, textAlign: 'center' }}>
                <Typography variant="body2" color="text.secondary">
                  No results found
                </Typography>
              </Box>
            ) : (
              <>
                {Object.entries(grouped).map(([entityName, items]) => (
                  <Box key={entityName}>
                    <Box sx={{ px: 2, pt: 1, pb: 0.5 }}>
                      <Chip label={entityName} size="small" variant="outlined" />
                    </Box>
                    <List dense disablePadding>
                      {items.map((item) => (
                        <ListItemButton
                          key={`${item.entityId}-${item.recordId}`}
                          onClick={() => handleResultClick(item.entityId, item.recordId)}
                        >
                          <ListItemText
                            primary={`Record #${item.recordId}`}
                            secondary={item.snippet ? item.snippet.substring(0, 80) : undefined}
                            primaryTypographyProps={{ variant: 'body2' }}
                            secondaryTypographyProps={{ variant: 'caption', noWrap: true }}
                          />
                        </ListItemButton>
                      ))}
                    </List>
                  </Box>
                ))}
                <ListItemButton onClick={handleViewAll} sx={{ justifyContent: 'center' }}>
                  <Typography variant="body2" color="primary">
                    View all results
                  </Typography>
                </ListItemButton>
              </>
            )}
          </Paper>
        </Popper>
      </Box>
    </ClickAwayListener>
  );
}
