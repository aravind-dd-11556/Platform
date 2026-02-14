import { useEffect } from 'react';
import { useSearchParams, useNavigate } from 'react-router-dom';
import {
  Box,
  Chip,
  CircularProgress,
  List,
  ListItemButton,
  ListItemText,
  Paper,
  Typography,
} from '@mui/material';
import { useAppDispatch, useAppSelector } from '@/store/hooks';
import { performSearch } from '@/store/searchSlice';

export default function SearchResults() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const dispatch = useAppDispatch();
  const { results, total, loading } = useAppSelector((state) => state.search);

  const query = searchParams.get('q') || '';

  useEffect(() => {
    if (query.trim().length >= 2) {
      dispatch(performSearch({ query, size: 50 }));
    }
  }, [dispatch, query]);

  // Group results by entity
  const grouped = results.reduce<Record<string, typeof results>>((acc, item) => {
    const key = item.entityName || `Entity ${item.entityId}`;
    if (!acc[key]) acc[key] = [];
    acc[key].push(item);
    return acc;
  }, {});

  return (
    <Box>
      <Typography variant="h5" sx={{ mb: 1 }}>
        Search Results
      </Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 3 }}>
        {query ? (
          <>
            {total} result{total !== 1 ? 's' : ''} for "{query}"
          </>
        ) : (
          'Enter a search query'
        )}
      </Typography>

      {loading && (
        <Box sx={{ display: 'flex', justifyContent: 'center', py: 4 }}>
          <CircularProgress />
        </Box>
      )}

      {!loading && results.length === 0 && query.length >= 2 && (
        <Paper variant="outlined" sx={{ p: 4, textAlign: 'center' }}>
          <Typography color="text.secondary">No results found for "{query}"</Typography>
        </Paper>
      )}

      {!loading &&
        Object.entries(grouped).map(([entityName, items]) => (
          <Box key={entityName} sx={{ mb: 3 }}>
            <Box sx={{ display: 'flex', alignItems: 'center', gap: 1, mb: 1 }}>
              <Chip label={entityName} color="primary" size="small" />
              <Typography variant="caption" color="text.secondary">
                {items.length} result{items.length !== 1 ? 's' : ''}
              </Typography>
            </Box>
            <Paper variant="outlined">
              <List dense disablePadding>
                {items.map((item, idx) => (
                  <ListItemButton
                    key={`${item.entityId}-${item.recordId}`}
                    divider={idx < items.length - 1}
                    onClick={() => navigate(`/entities/${item.entityId}/records/${item.recordId}`)}
                  >
                    <ListItemText
                      primary={`Record #${item.recordId}`}
                      secondary={item.snippet || undefined}
                      primaryTypographyProps={{ variant: 'body2', fontWeight: 500 }}
                      secondaryTypographyProps={{ variant: 'body2', color: 'text.secondary' }}
                    />
                  </ListItemButton>
                ))}
              </List>
            </Paper>
          </Box>
        ))}
    </Box>
  );
}
