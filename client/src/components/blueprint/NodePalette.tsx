import React from 'react';
import { Box, Typography, Divider } from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import EditIcon from '@mui/icons-material/Edit';
import ScheduleIcon from '@mui/icons-material/Schedule';
import WebhookIcon from '@mui/icons-material/Webhook';
import EmailIcon from '@mui/icons-material/Email';
import ApiIcon from '@mui/icons-material/Api';
import DescriptionIcon from '@mui/icons-material/Description';
import CallSplitIcon from '@mui/icons-material/CallSplit';
import LoopIcon from '@mui/icons-material/Loop';
import CheckCircleIcon from '@mui/icons-material/CheckCircle';
import AccountTreeIcon from '@mui/icons-material/AccountTree';

const NODE_CATEGORIES = [
  {
    category: 'Triggers',
    nodes: [
      { type: 'TRIGGER', label: 'Record Created', icon: AddIcon, description: 'When a record is created' },
      { type: 'TRIGGER', label: 'Record Updated', icon: EditIcon, description: 'When a record is updated' },
      { type: 'TRIGGER', label: 'Schedule', icon: ScheduleIcon, description: 'On a schedule (cron)' },
      { type: 'TRIGGER', label: 'Webhook', icon: WebhookIcon, description: 'External webhook trigger' },
    ],
  },
  {
    category: 'Actions',
    nodes: [
      { type: 'ACTION', label: 'Create Record', icon: AddIcon, description: 'Create a new record' },
      { type: 'ACTION', label: 'Update Record', icon: EditIcon, description: 'Update existing record' },
      { type: 'ACTION', label: 'Send Email', icon: EmailIcon, description: 'Send email notification' },
      { type: 'ACTION', label: 'API Call', icon: ApiIcon, description: 'Make HTTP API call' },
      { type: 'ACTION', label: 'Generate Document', icon: DescriptionIcon, description: 'Generate PDF/document' },
    ],
  },
  {
    category: 'Logic',
    nodes: [
      { type: 'CONDITION', label: 'If/Else', icon: CallSplitIcon, description: 'Conditional branching' },
      { type: 'LOOP', label: 'For Each', icon: LoopIcon, description: 'Iterate over records' },
      { type: 'WAIT', label: 'Wait', icon: ScheduleIcon, description: 'Delay execution' },
      { type: 'APPROVAL', label: 'Approval', icon: CheckCircleIcon, description: 'Request approval' },
      { type: 'SUBFLOW', label: 'Subflow', icon: AccountTreeIcon, description: 'Call another workflow' },
    ],
  },
];

export const NodePalette: React.FC = () => {
  const onDragStart = (event: React.DragEvent, nodeType: string, label: string) => {
    event.dataTransfer.setData(
      'application/reactflow',
      JSON.stringify({ type: nodeType, label })
    );
    event.dataTransfer.effectAllowed = 'move';
  };

  return (
    <Box
      sx={{
        width: 260,
        bgcolor: 'background.paper',
        borderRight: 1,
        borderColor: 'divider',
        p: 2,
        overflowY: 'auto',
        height: '100%',
      }}
    >
      <Typography variant="h6" gutterBottom>
        Node Palette
      </Typography>
      <Typography variant="caption" color="text.secondary" display="block" mb={2}>
        Drag nodes onto the canvas to build your workflow
      </Typography>

      {NODE_CATEGORIES.map((category, categoryIndex) => (
        <Box key={category.category} mb={2}>
          <Typography
            variant="subtitle2"
            color="text.secondary"
            sx={{ mb: 1, textTransform: 'uppercase', fontSize: '0.75rem', fontWeight: 600 }}
          >
            {category.category}
          </Typography>

          {category.nodes.map((node, nodeIndex) => {
            const IconComponent = node.icon;
            return (
              <Box
                key={`${categoryIndex}-${nodeIndex}`}
                draggable
                onDragStart={(e) => onDragStart(e, node.type, node.label)}
                sx={{
                  p: 1.5,
                  mb: 1,
                  border: 1,
                  borderColor: 'divider',
                  borderRadius: 1,
                  cursor: 'grab',
                  display: 'flex',
                  alignItems: 'flex-start',
                  gap: 1.5,
                  transition: 'all 0.2s',
                  '&:hover': {
                    bgcolor: 'action.hover',
                    borderColor: 'primary.main',
                    transform: 'translateX(4px)',
                  },
                  '&:active': {
                    cursor: 'grabbing',
                    opacity: 0.8,
                  },
                }}
              >
                <IconComponent fontSize="small" color="action" />
                <Box flex={1}>
                  <Typography variant="body2" fontWeight={500}>
                    {node.label}
                  </Typography>
                  <Typography variant="caption" color="text.secondary" display="block">
                    {node.description}
                  </Typography>
                </Box>
              </Box>
            );
          })}

          {categoryIndex < NODE_CATEGORIES.length - 1 && <Divider sx={{ my: 2 }} />}
        </Box>
      ))}
    </Box>
  );
};
