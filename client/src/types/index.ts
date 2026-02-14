// API Response types — matches backend ApiResponse.java
export interface ApiResponse<T> {
  data: T;
  metadata: ResponseMetadata;
  errors?: ApiError[];
}

export interface ResponseMetadata {
  requestId: string;
  timestamp: string;
  pagination?: PaginationInfo;
}

export interface PaginationInfo {
  page: number;
  pageSize: number;
  total: number;
  hasMore: boolean;
}

export interface ApiError {
  code: string;
  message: string;
  field?: string;
  details?: unknown;
}

// Entity Definition types
export interface EntityDefinition {
  id: number;
  name: string;
  label: string;
  pluralLabel?: string;
  description?: string;
  icon?: string;
  module?: string;
  tableName?: string;
  apiPath?: string;
  color?: string;
  nameFieldId?: string;
  sortOrder?: number;
  isSystem?: boolean;
  isAuditable?: boolean;
  isSearchable?: boolean;
  maxRecords?: number;
  status: string;
  createdAt: string;
  updatedAt: string;
  createdBy?: number;
  updatedBy?: number;
  version: number;
}

export interface EntityCreateRequest {
  name: string;
  label: string;
  pluralLabel?: string;
  description?: string;
  icon?: string;
  module?: string;
}

export interface EntityUpdateRequest {
  name?: string;
  label?: string;
  pluralLabel?: string;
  description?: string;
  icon?: string;
  module?: string;
}

// Workflow types
export interface MetaWorkflow {
  id: number;
  name: string;
  description?: string;
  triggerType: string;
  entityDefinitionId?: number;
  stepsJson?: string | any;
  active: boolean;
  executionCount?: number;
  status: string;
  createdAt: string;
  updatedAt: string;
  createdBy?: number;
}

export interface MetaWorkflowCreateRequest {
  name: string;
  description?: string;
  triggerType: string;
  entityDefinitionId: number;
  stepsJson?: string | any;
  active?: boolean;
}

export interface MetaWorkflowUpdateRequest {
  name?: string;
  description?: string;
  triggerType?: string;
  stepsJson?: string | any;
}

// Field Definition types
export interface FieldDefinition {
  id: number;
  name: string;
  label: string;
  fieldType: string;
  description?: string;
  defaultValue?: string;
  picklistValues?: string;
  formulaExpression?: string;
  lookupEntityName?: string;
  lookupFieldName?: string;
  validationRegex?: string;
  helpText?: string;
  placeholder?: string;
  maxLength?: number;
  entityDefinitionId: number;
  sortOrder?: number;
  required: boolean;
  unique: boolean;
  isSearchable: boolean;
  isSystem: boolean;
  minValue?: number;
  maxValue?: number;
  decimalPlaces?: number;
  columnName?: string;
  // Phase 5: Relationship & Advanced Field metadata
  lookupEntityId?: number;
  rollupFunction?: string;
  rollupFieldName?: string;
  rollupRelationshipId?: number;
  mirrorFieldName?: string;
  mirrorRelationshipId?: number;
  // AUTO_NUMBER configuration
  autoNumberPrefix?: string;
  autoNumberFormat?: string;
  autoNumberStartValue?: number;
  status: string;
  createdAt: string;
  updatedAt: string;
  createdBy?: number;
  updatedBy?: number;
  version: number;
}

export interface FieldCreateRequest {
  name: string;
  label: string;
  fieldType: string;
  description?: string;
  defaultValue?: string;
  picklistValues?: string;
  maxLength?: number;
  required?: boolean;
  unique?: boolean;
  validationRegex?: string;
  minValue?: number;
  maxValue?: number;
  // Phase 5
  lookupEntityName?: string;
  lookupFieldName?: string;
  formulaExpression?: string;
  rollupFunction?: string;
  rollupFieldName?: string;
  rollupRelationshipId?: number;
  mirrorFieldName?: string;
  mirrorRelationshipId?: number;
  // AUTO_NUMBER configuration
  autoNumberPrefix?: string;
  autoNumberFormat?: string;
  autoNumberStartValue?: number;
}

export interface FieldUpdateRequest {
  name?: string;
  label?: string;
  description?: string;
  defaultValue?: string;
  picklistValues?: string;
  maxLength?: number;
  required?: boolean;
  unique?: boolean;
  validationRegex?: string;
  minValue?: number;
  maxValue?: number;
}

// Record types — dynamic, field names are keys
export type RecordData = Record<string, unknown> & {
  id: number;
  createdAt?: string;
  updatedAt?: string;
  version?: number;
};

// Field type enum values
export const FIELD_TYPES = [
  'TEXT', 'MULTI_LINE_TEXT', 'RICH_TEXT', 'AUTO_NUMBER', 'EXTERNAL_ID',
  'NUMBER', 'DECIMAL', 'PERCENT', 'CURRENCY', 'FORMULA', 'ROLLUP_SUMMARY',
  'PICKLIST', 'MULTI_SELECT_PICKLIST', 'CHECKBOX', 'STATUS', 'RATING', 'PROGRESS',
  'DATE', 'DATE_TIME', 'WEEK', 'HOUR', 'TIME_TRACKING',
  'LOOKUP', 'USER_FIELD', 'PEOPLE', 'MIRROR',
  'IMAGE', 'FILE', 'URL',
  'EMAIL', 'PHONE',
  'TAGS', 'LOCATION', 'ADDRESS', 'COUNTRY', 'COLOR_PICKER', 'BUTTON',
] as const;

// Phase 5: Record relationship types
export interface RecordLinkRequest {
  targetEntityId: number;
  targetRecordId: number;
  relationshipType?: string;
  metadata?: Record<string, unknown>;
}

export interface RelatedRecordResponse {
  id: number;
  sourceEntityId: number;
  sourceRecordId: number;
  targetEntityId: number;
  targetRecordId: number;
  relationshipType: string;
  displayValue?: string;
  metadata?: Record<string, unknown>;
  createdAt?: string;
}

// Phase 6: Views & Saved Filters
export type FilterOperatorType =
  | 'EQUALS' | 'NOT_EQUALS'
  | 'GREATER_THAN' | 'GREATER_THAN_OR_EQUAL'
  | 'LESS_THAN' | 'LESS_THAN_OR_EQUAL'
  | 'CONTAINS' | 'NOT_CONTAINS'
  | 'STARTS_WITH' | 'ENDS_WITH'
  | 'IS_NULL' | 'IS_NOT_NULL'
  | 'IN';

export interface FilterCondition {
  field: string;
  op: FilterOperatorType;
  value?: string;
}

export interface FilterConfig {
  logic: 'AND' | 'OR';
  conditions: FilterCondition[];
}

export interface SortConfig {
  field: string;
  dir: 'asc' | 'desc';
}

export interface ViewDefinition {
  id: number;
  name: string;
  description?: string;
  viewType: string;
  entityDefinitionId: number;
  ownerUserId?: number;
  columns?: string[];
  filter?: FilterConfig;
  sort?: SortConfig[];
  config?: Record<string, any>;
  isDefault: boolean;
  isPublic: boolean;
  sortOrder?: number;
  rowsPerPage?: number;
  color?: string;
  icon?: string;
  status: string;
  createdAt: string;
  updatedAt: string;
  createdBy?: number;
  updatedBy?: number;
  version: number;
}

export interface ViewCreateRequest {
  name: string;
  description?: string;
  viewType: string;
  entityDefinitionId: number;
  columns?: string[];
  filter?: FilterConfig;
  sort?: SortConfig[];
  config?: Record<string, any>;
  isDefault?: boolean;
  isPublic?: boolean;
  sortOrder?: number;
  rowsPerPage?: number;
}

export interface ViewUpdateRequest {
  name?: string;
  description?: string;
  columns?: string[];
  filter?: FilterConfig;
  sort?: SortConfig[];
  config?: Record<string, any>;
  isDefault?: boolean;
  isPublic?: boolean;
  rowsPerPage?: number;
}

export const FILTER_OPERATORS: { value: FilterOperatorType; label: string; textOnly?: boolean; numOnly?: boolean }[] = [
  { value: 'EQUALS', label: 'equals' },
  { value: 'NOT_EQUALS', label: 'does not equal' },
  { value: 'CONTAINS', label: 'contains', textOnly: true },
  { value: 'NOT_CONTAINS', label: 'does not contain', textOnly: true },
  { value: 'STARTS_WITH', label: 'starts with', textOnly: true },
  { value: 'ENDS_WITH', label: 'ends with', textOnly: true },
  { value: 'GREATER_THAN', label: 'greater than', numOnly: true },
  { value: 'GREATER_THAN_OR_EQUAL', label: 'at least', numOnly: true },
  { value: 'LESS_THAN', label: 'less than', numOnly: true },
  { value: 'LESS_THAN_OR_EQUAL', label: 'at most', numOnly: true },
  { value: 'IS_NULL', label: 'is empty' },
  { value: 'IS_NOT_NULL', label: 'is not empty' },
  { value: 'IN', label: 'is any of' },
];

// Numeric field types that use bigint columns
export const NUMERIC_FIELD_TYPES = new Set([
  'NUMBER', 'CHECKBOX', 'RATING', 'LOOKUP', 'USER_FIELD',
]);

// Phase 7: Search types
export interface SearchResultItem {
  entityId: number;
  entityName: string;
  recordId: number;
  snippet: string;
  rank: number;
}

export interface SearchResultPage {
  results: SearchResultItem[];
  total: number;
  page: number;
  size: number;
}

// Phase 8: Security types
export interface FieldPermission {
  id: number;
  entityId: number;
  fieldId: number;
  fieldName: string;
  roleId: number;
  roleName: string;
  canRead: boolean;
  canEdit: boolean;
}

export interface FieldPermissionRequest {
  fieldId: number;
  roleId: number;
  canRead: boolean;
  canEdit: boolean;
}

export interface RecordShare {
  id: number;
  entityId: number;
  recordId: number;
  userId?: number;
  username?: string;
  roleId?: number;
  roleName?: string;
  accessType: string;
  createdAt?: string;
}

export interface RecordShareRequest {
  userId?: number;
  roleId?: number;
  accessType: string;
}

// Auth types
export interface LoginRequest {
  username: string;
  password: string;
}

export interface RegisterRequest {
  username: string;
  email: string;
  password: string;
  firstName?: string;
  lastName?: string;
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  expiresIn: number;
  user: UserInfo;
  mfaRequired?: boolean;
  refreshToken?: string;
  passwordExpired?: boolean;
  sessionExpiresIn?: number;
}

// Phase 9: Auth Config
export interface AuthConfig {
  passwordEnabled: boolean;
  mfaAvailable: boolean;
  oauthProviders: string[];
  samlEnabled: boolean;
  ldapEnabled: boolean;
}

// Phase 9: API Key types
export interface ApiKeyCreateRequest {
  name: string;
  scopes?: string;
  ipWhitelist?: string;
  expiresInDays?: number;
}

export interface ApiKeyResponse {
  id: number;
  name: string;
  keyPrefix: string;
  plainTextKey?: string;
  scopes?: string;
  ipWhitelist?: string;
  expiresAt?: string;
  lastUsedAt?: string;
  usageCount: number;
  status: string;
  createdAt: string;
}

// Phase 9: Security Policy
export interface SecurityPolicy {
  id: number;
  minPasswordLength: number;
  requireUppercase: boolean;
  requireLowercase: boolean;
  requireDigit: boolean;
  requireSpecialChar: boolean;
  passwordExpiryDays?: number;
  passwordHistoryCount: number;
  maxLoginAttempts: number;
  lockoutDurationMins: number;
  sessionTimeoutMins: number;
}

export interface SecurityPolicyUpdateRequest {
  minPasswordLength?: number;
  requireUppercase?: boolean;
  requireLowercase?: boolean;
  requireDigit?: boolean;
  requireSpecialChar?: boolean;
  passwordExpiryDays?: number;
  passwordHistoryCount?: number;
  maxLoginAttempts?: number;
  lockoutDurationMins?: number;
  sessionTimeoutMins?: number;
}

// Phase 9: MFA
export interface MfaSetupResponse {
  secret: string;
  qrCodeUri: string;
  backupCodes: string[];
}

// Phase 9: OAuth Provider
export interface OAuthProviderConfig {
  id: number;
  providerName: string;
  clientId: string;
  enabled: boolean;
  scopes?: string;
  createdAt: string;
}

export interface OAuthProviderConfigRequest {
  providerName: string;
  clientId: string;
  clientSecret: string;
  enabled: boolean;
  scopes?: string;
}

export interface OAuthLinkedAccount {
  id: number;
  providerName: string;
  providerEmail?: string;
  providerNameAttr?: string;
  linkedAt: string;
}

// Phase 9: Invitations
export interface InviteRequest {
  email: string;
  roleId?: number;
}

export interface InvitationResponse {
  id: number;
  email: string;
  roleId?: number;
  status: string;
  expiresAt: string;
  acceptedAt?: string;
  createdAt: string;
  invitedBy: number;
}

// Phase 9: Organizations
export interface OrganizationResponse {
  id: number;
  name: string;
  description?: string;
  parentOrgId?: number;
  orgType: string;
  status: string;
  createdAt: string;
}

export interface OrganizationRequest {
  name: string;
  description?: string;
  parentOrgId?: number;
  orgType?: string;
}

export interface SiteResponse {
  id: number;
  orgId: number;
  name: string;
  address?: string;
  city?: string;
  country?: string;
  timezone?: string;
  status: string;
  createdAt: string;
}

export interface SiteRequest {
  name: string;
  address?: string;
  city?: string;
  country?: string;
  timezone?: string;
}

// Phase 11: Event types
export interface PlatformEventResponse {
  id: string;
  tenantId: number;
  userId?: number;
  eventType: string;
  eventStatus: string;
  source: string;
  entityId?: number;
  recordId?: number;
  payload?: Record<string, unknown>;
  metadata?: Record<string, unknown>;
  correlationId?: string;
  errorMessage?: string;
  retryCount: number;
  createdAt?: string;
  publishedAt?: string;
}

// Phase 10: Cache Management
export interface CacheStats {
  cacheNames: string[];
  keyCounts: Record<string, number>;
  usedMemory?: string;
  peakMemory?: string;
}

export interface UserInfo {
  id: number;
  username: string;
  email: string;
  firstName?: string;
  lastName?: string;
  roles: RoleInfo[];
  status: string;
  createdAt: string;
}

export interface RoleInfo {
  id: number;
  roleName: string;
  description?: string;
  isSystemRole: boolean;
  status: string;
}

// Phase 12: Automation Rules
export interface AutomationRuleCondition {
  field: string;
  operator: string;
  value: string;
  value2?: string;
}

export interface AutomationRuleAction {
  type: string;
  field?: string;
  value?: unknown;
  targetEntityId?: number;
  targetRecordId?: number;
  fields?: Record<string, unknown>;
  template?: string;
  to?: string;
  assignToUserId?: number;
  newStatus?: string;
  approverUserId?: number;
  approvalReason?: string;
  webhookUrl?: string;
}

export interface AutomationRule {
  id: number;
  name: string;
  description?: string;
  entityDefinitionId: number;
  triggerType: string;
  fieldChangedName?: string;
  cronExpression?: string;
  conditionLogic?: string;
  errorHandling?: string;
  conditions?: AutomationRuleCondition[];
  actions: AutomationRuleAction[];
  active: boolean;
  executionCount?: number;
  lastExecutionTime?: string;
  maxExecutionsPerHour?: number;
  workflowId?: number;
  sortOrder?: number;
  status: string;
  createdAt: string;
  updatedAt: string;
  createdBy?: number;
}

export interface RuleExecutionResult {
  instanceId: number;
  ruleId: number;
  ruleName: string;
  entityId: number;
  recordId: number;
  instanceStatus: string;
  errorMessage?: string;
  startedAt?: string;
  completedAt?: string;
  executionLog?: Record<string, unknown>[];
}

export interface ApprovalResponse {
  id: number;
  entityId: number;
  recordId: number;
  approverUserId: number;
  requestedByUserId: number;
  approvalStatus: string;
  comments?: string;
  requestReason?: string;
  ruleId?: number;
  respondedAt?: string;
  createdAt: string;
}

export const TRIGGER_TYPES = [
  'RECORD_CREATED', 'RECORD_UPDATED', 'RECORD_DELETED',
  'FIELD_CHANGED', 'SCHEDULED',
] as const;

export const ACTION_TYPES = [
  'UPDATE_FIELD', 'CREATE_RECORD', 'UPDATE_RECORD', 'DELETE_RECORD',
  'SEND_EMAIL', 'CREATE_TASK', 'ASSIGN_RECORD', 'CHANGE_STATUS',
  'APPROVAL_REQUEST', 'CALL_WEBHOOK',
] as const;

export const CONDITION_OPERATORS = [
  'EQUALS', 'NOT_EQUALS', 'GREATER_THAN', 'LESS_THAN',
  'GREATER_THAN_OR_EQUAL', 'LESS_THAN_OR_EQUAL',
  'LIKE', 'IN', 'BETWEEN', 'IS_NULL', 'IS_NOT_NULL',
] as const;

// Phase 14: Analytics, Reporting & Dashboards

export interface WidgetConfig {
  id: string;
  title: string;
  type: 'CHART' | 'KPI' | 'TABLE';
  entityId: number;
  chartType?: 'BAR' | 'LINE' | 'PIE';
  metric: string;
  metricField?: string;
  groupByField?: string;
  filter?: FilterConfig;
  width?: number;
  height?: number;
}

export interface DashboardRequest {
  name: string;
  description?: string;
  widgets?: WidgetConfig[];
  isPublic?: boolean;
  color?: string;
}

export interface DashboardResponse {
  id: number;
  name: string;
  description?: string;
  widgets: WidgetConfig[];
  isPublic: boolean;
  isDefault: boolean;
  color?: string;
  ownerUserId?: number;
  createdAt: string;
  updatedAt: string;
  status: string;
}

export interface AggregationRequest {
  entityId: number;
  metric: 'COUNT' | 'SUM' | 'AVG' | 'MAX' | 'MIN';
  metricField?: string;
  groupByField?: string;
  filter?: FilterConfig;
  limit?: number;
}

export interface AggregationResult {
  groupValue: string | null;
  value: number | null;
  count: number;
}

export interface AggregationResponse {
  entityId: number;
  entityName: string;
  metric: string;
  metricField?: string;
  groupByField?: string;
  results: AggregationResult[];
  total: number;
}

export interface ReportRequest {
  name: string;
  description?: string;
  entityDefinitionId: number;
  reportType: 'AGGREGATE' | 'TABULAR';
  columns?: string[];
  filter?: FilterConfig;
  groupByFields?: string[];
  sort?: SortConfig[];
  metricFunction?: string;
  metricField?: string;
  isPublic?: boolean;
}

export interface ReportResponse {
  id: number;
  name: string;
  description?: string;
  entityDefinitionId: number;
  reportType: string;
  columns?: string[];
  filter?: FilterConfig;
  groupByFields?: string[];
  sort?: SortConfig[];
  metricFunction?: string;
  metricField?: string;
  isPublic: boolean;
  ownerUserId?: number;
  createdAt: string;
  updatedAt: string;
  status: string;
}

export interface ReportExecutionResponse {
  reportType: string;
  aggregation?: AggregationResponse;
  data?: Record<string, unknown>[];
  page?: number;
  pageSize?: number;
  total?: number;
  hasMore?: boolean;
}

export interface WidgetData {
  widgetId: string;
  title: string;
  type: string;
  labels?: string[];
  values?: number[];
  value?: number;
  label?: string;
  total?: number;
  error?: string;
}

// --- Forms & Surveys ---

export interface FormFieldConfig {
  fieldName: string;
  label?: string;
  placeholder?: string;
  helpText?: string;
  required?: boolean;
  page?: number;
  order?: number;
  width?: 'full' | 'half';
  defaultValue?: string;
  hidden?: boolean;
}

export interface FormPageConfig {
  title: string;
  description?: string;
}

export interface ConditionalAction {
  type: 'SHOW' | 'HIDE' | 'REQUIRE' | 'UNREQUIRE';
  targetField: string;
}

export interface ConditionalRule {
  id: string;
  sourceField: string;
  operator: 'EQUALS' | 'NOT_EQUALS' | 'CONTAINS' | 'IS_EMPTY' | 'IS_NOT_EMPTY';
  value: string;
  actions: ConditionalAction[];
}

export interface FormSettings {
  themeColor?: string;
  showProgressBar?: boolean;
  requireLogin?: boolean;
  confirmationMessage?: string;
  redirectUrl?: string;
  notifyEmail?: string;
  closedMessage?: string;
}

export interface FormRequest {
  name: string;
  description?: string;
  formType: 'FORM' | 'SURVEY';
  entityDefinitionId: number;
  fields?: FormFieldConfig[];
  pages?: FormPageConfig[];
  conditionalRules?: ConditionalRule[];
  settings?: FormSettings;
  isPublic?: boolean;
  allowMultipleResponses?: boolean;
  thankYouMessage?: string;
  submitButtonText?: string;
}

export interface FormResponse extends FormRequest {
  id: number;
  slug: string;
  isPublished: boolean;
  responseCount: number;
  createdAt: string;
  updatedAt: string;
}

export interface FormStatsResponse {
  totalResponses: number;
  todayResponses: number;
  fieldStats: {
    fieldName: string;
    label: string;
    responseCount: number;
    topValues?: { value: string; count: number }[];
  }[];
}

// ─── Document Management ────────────────────────────────────────────

export interface DocumentUploadResponse {
  id: number;
  fileName: string;
  fileSize: number;
  mimeType: string;
  folderPath?: string;
  description?: string;
  tags?: string[];
  versionNumber: number;
  isLatest: boolean;
  entityId?: number;
  recordId?: number;
  checksum?: string;
  createdAt: string;
  updatedAt: string;
  createdBy?: number;
}

export interface DocumentUpdateRequest {
  description?: string;
  folderPath?: string;
  tags?: string[];
}

export interface DocumentTemplateRequest {
  name: string;
  description?: string;
  entityId?: number;
  content: string;
  placeholders?: string[];
  format?: string;
  category?: string;
}

export interface DocumentTemplateResponse {
  id: number;
  name: string;
  description?: string;
  entityId?: number;
  content: string;
  placeholders?: string[];
  format: string;
  category?: string;
  isActive: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface TemplateFillRequest {
  recordId?: number;
  additionalValues?: Record<string, string>;
}

export interface TemplateFillResponse {
  filledContent: string;
  unresolvedPlaceholders: string[];
}

export interface SignatureRequestCreateRequest {
  documentId: number;
  title?: string;
  message?: string;
  signingType?: string;
  expiresInDays?: number;
  signers: SignerInfo[];
}

export interface SignerInfo {
  userId: number;
  email?: string;
  order?: number;
}

export interface SignatureRequestResponse {
  id: number;
  documentId: number;
  documentName: string;
  requesterId: number;
  title?: string;
  message?: string;
  signingType: string;
  requestStatus: string;
  expiresAt?: string;
  completedAt?: string;
  signatures: SignatureResponse[];
  createdAt: string;
  updatedAt: string;
}

export interface SignatureResponse {
  id: number;
  signerUserId: number;
  signerEmail?: string;
  signOrder: number;
  signerStatus: string;
  signedAt?: string;
  declinedAt?: string;
  declineReason?: string;
  signatureType?: string;
  reminderCount: number;
}

export interface DocumentActivityResponse {
  id: number;
  documentId: number;
  userId?: number;
  activityType: string;
  details?: string;
  ipAddress?: string;
  createdAt: string;
}

// ========================================
// Phase 17: Enterprise Features (License, Portal, Sandbox)
// ========================================

// License Management Types
export interface LicenseCreateRequest {
  licenseType: string;
  subscriptionTier: string;
  organizationId?: number;
  startDate: string;
  endDate?: string;
  maxUsers?: number;
  maxStorageGb?: number;
  maxApiCallsPerMonth?: number;
  features?: Record<string, any>;
  pricing?: Record<string, any>;
}

export interface LicenseUpdateRequest {
  subscriptionTier?: string;
  endDate?: string;
  maxUsers?: number;
  maxStorageGb?: number;
  maxApiCallsPerMonth?: number;
  features?: Record<string, any>;
}

export interface LicenseResponse {
  id: number;
  licenseKey: string;
  licenseType: string;
  subscriptionTier?: string;
  licenseStatus: string;
  organizationId?: number;
  startDate: string;
  endDate?: string;
  maxUsers?: number;
  maxStorageGb?: number;
  maxApiCallsPerMonth?: number;
  features?: Record<string, any>;
  pricing?: Record<string, any>;
  createdAt: string;
  updatedAt: string;
}

export interface LicenseUsageResponse {
  usageDate: string;
  activeUsers: number;
  storageUsedGb: number;
  apiCalls: number;
  recordsCreated: number;
  recordsUpdated: number;
}

export interface FeatureCheckResponse {
  featureCode: string;
  isEnabled: boolean;
  quota?: number;
  used?: number;
  remaining?: number;
}

export interface LicenseFeatureRequest {
  featureCode: string;
  quota?: number;
}

// Portal Management Types
export interface PortalCreateRequest {
  portalType: string;
  portalName: string;
  portalSlug: string;
  customDomain?: string;
  organizationId?: number;
  branding?: Record<string, any>;
  authConfig?: Record<string, any>;
  features?: Record<string, any>;
}

export interface PortalUpdateRequest {
  portalName?: string;
  customDomain?: string;
  branding?: Record<string, any>;
  authConfig?: Record<string, any>;
  features?: Record<string, any>;
}

export interface PortalResponse {
  id: number;
  portalType: string;
  portalName: string;
  portalSlug: string;
  customDomain?: string;
  organizationId?: number;
  branding?: Record<string, any>;
  authConfig?: Record<string, any>;
  features?: Record<string, any>;
  isActive: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface PortalUserRequest {
  userId: number;
  accessLevel: string;
}

export interface PortalUserResponse {
  id: number;
  portalId: number;
  userId: number;
  username?: string;
  accessLevel: string;
  grantedAt: string;
  lastAccessedAt?: string;
}

export interface PortalFeatureRequest {
  featureCode: string;
}

export interface PortalFeatureResponse {
  id: number;
  portalId: number;
  featureCode: string;
  isEnabled: boolean;
}

// Sandbox Management Types
export interface SandboxCreateRequest {
  sandboxType: string;
  sandboxName: string;
  sandboxSlug: string;
  organizationId?: number;
  autoResetEnabled?: boolean;
  resetIntervalDays?: number;
  expiresInDays?: number;
}

export interface SandboxUpdateRequest {
  sandboxName?: string;
  autoResetEnabled?: boolean;
  resetIntervalDays?: number;
  expiresAt?: string;
}

export interface SandboxResponse {
  id: number;
  sandboxType: string;
  sandboxName: string;
  sandboxSlug: string;
  organizationId?: number;
  sourceTenantId?: number;
  isActive: boolean;
  autoResetEnabled: boolean;
  resetIntervalDays?: number;
  lastResetAt?: string;
  expiresAt?: string;
  createdAt: string;
  updatedAt: string;
}

export interface SandboxPromotionRequest {
  targetTenantId: number;
  promotionType: string;
  entitiesPromoted?: number[];
  entityNames?: string[];
}

export interface SandboxPromotionResponse {
  id: number;
  sandboxId: number;
  targetTenantId: number;
  promotionType: string;
  entitiesPromoted?: string[];
  recordsPromoted?: number;
  promotionStatus: string;
  errorMessage?: string;
  startedAt?: string;
  completedAt?: string;
}

export interface SandboxCopyRequest {
  sourceTenantId: number;
  sandboxName: string;
  sandboxSlug: string;
  sandboxType: string;
  expiresInDays?: number;
}

export interface SandboxSeedRequest {
  seedType: string;
}

export interface SandboxConfigRequest {
  configKey: string;
  configValue: string;
}

// Infrastructure Configuration Types
export interface InfrastructureConfigRequest {
  infrastructureLayer: string;
  providerType: string;
  providerConfig: Record<string, any>;
  isActive?: boolean;
  isDefault?: boolean;
}

export interface InfrastructureConfigResponse {
  id: number;
  tenantId: number;
  infrastructureLayer: string;
  providerType: string;
  providerConfig: Record<string, any>;
  isActive: boolean;
  isDefault: boolean;
  status: string;
  createdAt: string;
  updatedAt: string;
  createdBy?: number;
  updatedBy?: number;
}

// Comments
export interface CommentCreateRequest {
  content: string;
  contentType?: string;
  isInternal?: boolean;
  parentId?: number;
}

export interface CommentUpdateRequest {
  content: string;
}

export interface CommentResponse {
  id: number;
  entityId: number;
  recordId: number;
  parentId?: number;
  content: string;
  contentType: string;
  isInternal: boolean;
  createdBy: number;
  createdByUsername?: string;
  createdAt: string;
  updatedAt: string;
}

// Re-export blueprint types
export * from './blueprint';

// Webhook Types
export interface WebhookEndpointRequest {
  name: string;
  url: string;
  events: string[];
  secret?: string;
  isActive?: boolean;
  description?: string;
  headers?: Record<string, string>;
  entityId?: number;
  retryConfig?: Record<string, any>;
}

export interface WebhookEndpointResponse {
  id: number;
  tenantId: number;
  name: string;
  url: string;
  events: string[];
  secretPreview?: string;
  isActive: boolean;
  description?: string;
  headers?: Record<string, string>;
  entityId?: number;
  retryConfig?: Record<string, any>;
  totalDeliveries?: number;
  successfulDeliveries?: number;
  failedDeliveries?: number;
  status: string;
  createdAt: string;
  updatedAt: string;
}

export interface WebhookDeliveryResponse {
  id: number;
  webhookId: number;
  eventType: string;
  deliveryStatus: 'PENDING' | 'SUCCESS' | 'FAILED' | 'RETRYING';
  responseStatus?: number;
  responseBody?: string;
  errorMessage?: string;
  attemptCount: number;
  responseTimeMs?: number;
  deliveredAt?: string;
  nextRetryAt?: string;
  createdAt: string;
}
