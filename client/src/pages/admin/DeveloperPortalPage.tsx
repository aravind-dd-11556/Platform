import { useState, useEffect } from 'react';
import {
  Alert, Box, Button, Card, CardContent, CardActions, Divider, Grid,
  IconButton, Link, Paper, Stack, Tab, Tabs, Tooltip, Typography,
} from '@mui/material';
import {
  Code as CodeIcon,
  Download as DownloadIcon,
  Key as KeyIcon,
  Launch as LaunchIcon,
  ContentCopy as CopyIcon,
  CheckCircle as CheckIcon,
  Api as ApiIcon,
  Schema as SchemaIcon,
  Webhook as WebhookIcon,
  Security as SecurityIcon,
  Analytics as AnalyticsIcon,
  Description as DocsIcon,
} from '@mui/icons-material';
import { apiKeyService } from '@/services/apiKeyService';
import type { ApiKeyResponse } from '@/types';

const API_BASE = window.location.origin + '/api/v1';

const SDK_CARDS = [
  {
    language: 'typescript',
    label: 'TypeScript / JavaScript',
    icon: '🟨',
    description: 'Fully typed client for Node.js, browsers, and React apps.',
    installCmd: 'npm install @platform/sdk',
    example: `import { PlatformClient } from '@platform/sdk';

const client = new PlatformClient({
  baseUrl: '${API_BASE}',
  apiKey: 'your-api-key',
});

const records = await client.records.list(entityId);`,
  },
  {
    language: 'python',
    label: 'Python',
    icon: '🐍',
    description: 'Python client with async support (asyncio / aiohttp).',
    installCmd: 'pip install platform-sdk',
    example: `from platform_sdk import PlatformClient

client = PlatformClient(
    base_url="${API_BASE}",
    api_key="your-api-key"
)

records = client.records.list(entity_id=1)`,
  },
  {
    language: 'java',
    label: 'Java',
    icon: '☕',
    description: 'Java / Spring-friendly client with builder pattern.',
    installCmd: '<dependency>com.platform:platform-sdk:1.0.0</dependency>',
    example: `PlatformClient client = PlatformClient.builder()
    .baseUrl("${API_BASE}")
    .apiKey("your-api-key")
    .build();

List<Map<String,Object>> records = client.records().list(entityId);`,
  },
];

const FEATURE_TILES = [
  { icon: <ApiIcon color="primary" />, label: 'REST API', desc: 'Full CRUD for entities, records, views, fields', link: '/swagger-ui.html' },
  { icon: <SchemaIcon color="secondary" />, label: 'GraphQL', desc: 'Flexible query language for complex data needs', link: '/graphiql' },
  { icon: <CodeIcon sx={{ color: 'orange' }} />, label: 'OQL', desc: 'Object Query Language — SQL-like over the platform', link: '/api/v1/oql' },
  { icon: <WebhookIcon sx={{ color: 'teal' }} />, label: 'Webhooks', desc: 'Real-time push events to your endpoints', link: '/api/v1/webhooks' },
  { icon: <SecurityIcon sx={{ color: 'red' }} />, label: 'Auth & Security', desc: 'OAuth, API Keys, SAML, LDAP, MFA', link: '/api/v1/auth/config' },
  { icon: <AnalyticsIcon sx={{ color: 'green' }} />, label: 'Analytics', desc: 'Aggregations, reports, dashboards, exports', link: '/api/v1/analytics' },
];

function CodeBlock({ code }: { code: string }) {
  const [copied, setCopied] = useState(false);

  const copy = () => {
    navigator.clipboard.writeText(code).then(() => {
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    });
  };

  return (
    <Box sx={{ position: 'relative', bgcolor: '#1e1e1e', borderRadius: 1, p: 2, mt: 1 }}>
      <Tooltip title={copied ? 'Copied!' : 'Copy'}>
        <IconButton
          size="small"
          onClick={copy}
          sx={{ position: 'absolute', top: 8, right: 8, color: 'grey.400' }}
        >
          {copied ? <CheckIcon fontSize="small" /> : <CopyIcon fontSize="small" />}
        </IconButton>
      </Tooltip>
      <Typography
        component="pre"
        variant="body2"
        sx={{
          fontFamily: 'monospace',
          color: '#d4d4d4',
          whiteSpace: 'pre-wrap',
          wordBreak: 'break-word',
          m: 0,
          pr: 4,
        }}
      >
        {code}
      </Typography>
    </Box>
  );
}

function QuickStartTab({ apiKey }: { apiKey: string | null }) {
  const authHeader = apiKey ? `X-API-Key: ${apiKey}` : 'X-API-Key: YOUR_API_KEY';

  return (
    <Stack spacing={3}>
      <Box>
        <Typography variant="h6" gutterBottom>1. Authentication</Typography>
        <Typography variant="body2" color="text.secondary" gutterBottom>
          All API requests require an API key sent in the <code>X-API-Key</code> header,
          or a Bearer JWT token in <code>Authorization: Bearer &lt;token&gt;</code>.
        </Typography>
        <CodeBlock code={`curl ${API_BASE}/records/1 \\
  -H "${authHeader}"`} />
      </Box>

      <Divider />

      <Box>
        <Typography variant="h6" gutterBottom>2. Login (get JWT)</Typography>
        <CodeBlock code={`curl -X POST ${API_BASE}/auth/login \\
  -H "Content-Type: application/json" \\
  -d '{"usernameOrEmail": "user@example.com", "password": "password"}'`} />
      </Box>

      <Divider />

      <Box>
        <Typography variant="h6" gutterBottom>3. Create a Record</Typography>
        <CodeBlock code={`curl -X POST ${API_BASE}/records/1 \\
  -H "Authorization: Bearer <token>" \\
  -H "Content-Type: application/json" \\
  -d '{"name": "Acme Corp", "status": "Active"}'`} />
      </Box>

      <Divider />

      <Box>
        <Typography variant="h6" gutterBottom>4. List Records</Typography>
        <CodeBlock code={`curl "${API_BASE}/records/1?page=0&size=20&sortBy=createdAt&sortDir=desc" \\
  -H "Authorization: Bearer <token>"`} />
      </Box>

      <Divider />

      <Box>
        <Typography variant="h6" gutterBottom>5. GraphQL Query</Typography>
        <CodeBlock code={`curl -X POST ${API_BASE}/graphql \\
  -H "Authorization: Bearer <token>" \\
  -H "Content-Type: application/json" \\
  -d '{"query": "{ records(entityId: 1) { id fields } }"}'`} />
      </Box>
    </Stack>
  );
}

function SdksTab() {
  const [downloading, setDownloading] = useState<string | null>(null);

  const download = async (lang: string) => {
    setDownloading(lang);
    try {
      const res = await fetch(`/api/v1/developer/sdks/${lang}`);
      if (res.ok) {
        const blob = await res.blob();
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `platform-sdk-${lang}.zip`;
        a.click();
        URL.revokeObjectURL(url);
      }
    } finally {
      setDownloading(null);
    }
  };

  return (
    <Grid container spacing={3}>
      {SDK_CARDS.map(sdk => (
        <Grid item xs={12} md={4} key={sdk.language}>
          <Card variant="outlined" sx={{ height: '100%', display: 'flex', flexDirection: 'column' }}>
            <CardContent sx={{ flexGrow: 1 }}>
              <Stack direction="row" alignItems="center" gap={1} mb={1}>
                <Typography fontSize={24}>{sdk.icon}</Typography>
                <Typography variant="h6">{sdk.label}</Typography>
              </Stack>
              <Typography variant="body2" color="text.secondary" mb={2}>
                {sdk.description}
              </Typography>
              <Typography variant="caption" color="text.secondary" display="block" mb={0.5}>
                Install
              </Typography>
              <CodeBlock code={sdk.installCmd} />
              <Typography variant="caption" color="text.secondary" display="block" mt={2} mb={0.5}>
                Example
              </Typography>
              <CodeBlock code={sdk.example} />
            </CardContent>
            <CardActions>
              <Button
                startIcon={<DownloadIcon />}
                onClick={() => download(sdk.language)}
                disabled={downloading === sdk.language}
                size="small"
              >
                {downloading === sdk.language ? 'Downloading...' : 'Download SDK'}
              </Button>
            </CardActions>
          </Card>
        </Grid>
      ))}
    </Grid>
  );
}

function ApiReferenceTab() {
  return (
    <Stack spacing={3}>
      <Alert severity="info" icon={<DocsIcon />}>
        Interactive API documentation is available via Swagger UI. All endpoints are documented with request/response schemas.
      </Alert>
      <Grid container spacing={2}>
        {FEATURE_TILES.map(tile => (
          <Grid item xs={12} sm={6} md={4} key={tile.label}>
            <Card variant="outlined" sx={{ cursor: 'pointer', '&:hover': { borderColor: 'primary.main' } }}>
              <CardContent>
                <Stack direction="row" alignItems="center" gap={1} mb={1}>
                  {tile.icon}
                  <Typography variant="subtitle1" fontWeight={500}>{tile.label}</Typography>
                </Stack>
                <Typography variant="body2" color="text.secondary">{tile.desc}</Typography>
              </CardContent>
              <CardActions>
                <Button size="small" endIcon={<LaunchIcon />} href={tile.link} target="_blank" rel="noopener">
                  Open
                </Button>
              </CardActions>
            </Card>
          </Grid>
        ))}
      </Grid>

      <Divider />

      <Box>
        <Typography variant="h6" gutterBottom>OpenAPI Specification</Typography>
        <Typography variant="body2" color="text.secondary" mb={2}>
          Download the machine-readable OpenAPI 3.0 spec to generate client code, Postman collections, or integration tests.
        </Typography>
        <Stack direction="row" gap={2} flexWrap="wrap">
          <Button variant="outlined" startIcon={<DownloadIcon />} href="/v3/api-docs" download="openapi.json" target="_blank">
            Download JSON Spec
          </Button>
          <Button variant="outlined" startIcon={<LaunchIcon />} href="/swagger-ui.html" target="_blank" rel="noopener">
            Open Swagger UI
          </Button>
        </Stack>
      </Box>

      <Divider />

      <Box>
        <Typography variant="h6" gutterBottom>Base URL</Typography>
        <CodeBlock code={API_BASE} />
      </Box>

      <Box>
        <Typography variant="h6" gutterBottom>Response Format</Typography>
        <Typography variant="body2" color="text.secondary" gutterBottom>
          All REST responses follow a consistent envelope:
        </Typography>
        <CodeBlock code={`{
  "success": true,
  "data": { ... },
  "errors": null,
  "pagination": {
    "page": 0,
    "size": 20,
    "totalElements": 100,
    "hasNext": true
  }
}`} />
      </Box>
    </Stack>
  );
}

export default function DeveloperPortalPage() {
  const [tab, setTab] = useState(0);
  const [apiKeys, setApiKeys] = useState<ApiKeyResponse[]>([]);

  useEffect(() => {
    apiKeyService.listMine().then(setApiKeys).catch(() => {});
  }, []);

  const latestKey = apiKeys.find(k => k.status !== 'REVOKED')?.keyPrefix;

  return (
    <Box sx={{ p: 3 }}>
      <Stack direction="row" alignItems="center" gap={1} mb={1}>
        <CodeIcon color="primary" fontSize="large" />
        <Typography variant="h5" fontWeight={600}>Developer Portal</Typography>
      </Stack>
      <Typography variant="body2" color="text.secondary" mb={3}>
        Build applications on top of the Platform using REST, GraphQL, OQL, or our SDKs.
      </Typography>

      {latestKey && (
        <Paper variant="outlined" sx={{ p: 2, mb: 3, bgcolor: 'primary.50', borderColor: 'primary.200' }}>
          <Stack direction="row" alignItems="center" gap={1}>
            <KeyIcon color="primary" fontSize="small" />
            <Typography variant="body2">
              Your active API key: <strong>{latestKey}...</strong>
              {' '}
              <Link href="/settings/api-keys" underline="hover" fontSize="small">Manage keys →</Link>
            </Typography>
          </Stack>
        </Paper>
      )}

      <Tabs value={tab} onChange={(_, v) => setTab(v)} sx={{ mb: 3, borderBottom: 1, borderColor: 'divider' }}>
        <Tab label="Quick Start" />
        <Tab label="SDKs" />
        <Tab label="API Reference" />
      </Tabs>

      {tab === 0 && <QuickStartTab apiKey={latestKey ?? null} />}
      {tab === 1 && <SdksTab />}
      {tab === 2 && <ApiReferenceTab />}
    </Box>
  );
}
