import { useEffect } from 'react';
import { Routes, Route, Navigate } from 'react-router-dom';
import AppLayout from '@/components/layout/AppLayout';
import ProtectedRoute from '@/components/auth/ProtectedRoute';
import LoginPage from '@/pages/LoginPage';
import RegisterPage from '@/pages/RegisterPage';
import EntityList from '@/pages/EntityList';
import EntityDetail from '@/pages/EntityDetail';
import RecordForm from '@/pages/RecordForm';
import SearchResults from '@/pages/SearchResults';
import OAuthCallback from '@/pages/OAuthCallback';
import AcceptInvitationPage from '@/pages/AcceptInvitationPage';
import SecurityPolicyPage from '@/pages/admin/SecurityPolicyPage';
import ApiKeysPage from '@/pages/admin/ApiKeysPage';
import UserInvitationsPage from '@/pages/admin/UserInvitationsPage';
import OAuthProvidersPage from '@/pages/admin/OAuthProvidersPage';
import OrganizationsPage from '@/pages/admin/OrganizationsPage';
import CacheManagementPage from '@/pages/admin/CacheManagementPage';
import EventLogPage from '@/pages/admin/EventLogPage';
import AutomationRulesPage from '@/pages/admin/AutomationRulesPage';
import ApprovalsPage from '@/pages/admin/ApprovalsPage';
import GraphQLPlaygroundPage from '@/pages/admin/GraphQLPlaygroundPage';
import OqlConsolePage from '@/pages/admin/OqlConsolePage';
import DashboardListPage from '@/pages/admin/DashboardListPage';
import DashboardViewPage from '@/pages/admin/DashboardViewPage';
import DashboardEditPage from '@/pages/admin/DashboardEditPage';
import ReportsPage from '@/pages/admin/ReportsPage';
import FormListPage from '@/pages/admin/FormListPage';
import FormBuilderPage from '@/pages/admin/FormBuilderPage';
import FormResponsesPage from '@/pages/admin/FormResponsesPage';
import PublicFormPage from '@/pages/PublicFormPage';
import DocumentListPage from '@/pages/admin/DocumentListPage';
import DocumentTemplateListPage from '@/pages/admin/DocumentTemplateListPage';
import SignatureRequestsPage from '@/pages/admin/SignatureRequestsPage';
import MfaSetupPage from '@/pages/MfaSetupPage';
import ChangePasswordPage from '@/pages/ChangePasswordPage';
// Phase 17: Enterprise Features
import LicenseListPage from '@/pages/admin/LicenseListPage';
import LicenseDetailPage from '@/pages/admin/LicenseDetailPage';
import PortalListPage from '@/pages/admin/PortalListPage';
import PortalDetailPage from '@/pages/admin/PortalDetailPage';
import SandboxListPage from '@/pages/admin/SandboxListPage';
import SandboxDetailPage from '@/pages/admin/SandboxDetailPage';
import SandboxPromotionPage from '@/pages/admin/SandboxPromotionPage';
import LicenseUsagePage from '@/pages/admin/LicenseUsagePage';
import SubscriptionManagePage from '@/pages/settings/SubscriptionManagePage';
// Phase 20A: Infrastructure Configuration
import InfrastructureListPage from '@/pages/admin/InfrastructureListPage';
// Phase 18: Blueprint Visual Designer
import { BlueprintListPage } from '@/pages/admin/BlueprintListPage';
import { BlueprintPage } from '@/pages/admin/BlueprintPage';
// Phase 18: Developer Experience
import WebhooksPage from '@/pages/admin/WebhooksPage';
import DeveloperPortalPage from '@/pages/admin/DeveloperPortalPage';
// Departments, Territories, Teams
import DepartmentsPage from '@/pages/admin/DepartmentsPage';
import TerritoriesPage from '@/pages/admin/TerritoriesPage';
import TeamsPage from '@/pages/admin/TeamsPage';
// E-Commerce Storefront
import ProductListPage from '@/pages/ecommerce/storefront/ProductListPage';
import ProductDetailPage from '@/pages/ecommerce/storefront/ProductDetailPage';
import CartPage from '@/pages/ecommerce/storefront/CartPage';
import CheckoutPage from '@/pages/ecommerce/storefront/CheckoutPage';
import OrderConfirmationPage from '@/pages/ecommerce/storefront/OrderConfirmationPage';
import OrderHistoryPage from '@/pages/ecommerce/storefront/OrderHistoryPage';
import AccountPage from '@/pages/ecommerce/storefront/AccountPage';
import CategoryPage from '@/pages/ecommerce/storefront/CategoryPage';
// E-Commerce Admin
import StoreDashboardPage from '@/pages/ecommerce/admin/StoreDashboardPage';
import ProductManagementPage from '@/pages/ecommerce/admin/ProductManagementPage';
import OrderManagementPage from '@/pages/ecommerce/admin/OrderManagementPage';
import CustomerManagementPage from '@/pages/ecommerce/admin/CustomerManagementPage';
import InventoryPage from '@/pages/ecommerce/admin/InventoryPage';
import { useAppDispatch, useAppSelector } from '@/store/hooks';
import { fetchCurrentUser } from '@/store/authSlice';
import { useTokenRefresh } from '@/hooks/useTokenRefresh';

function App() {
  const dispatch = useAppDispatch();
  const { token, user } = useAppSelector((state) => state.auth);

  useTokenRefresh();

  useEffect(() => {
    if (token && !user) {
      dispatch(fetchCurrentUser());
    }
  }, [dispatch, token, user]);

  return (
    <Routes>
      {/* Public routes */}
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />
      <Route path="/oauth-callback" element={<OAuthCallback />} />
      <Route path="/invitations/:token" element={<AcceptInvitationPage />} />
      <Route path="/forms/:slug" element={<PublicFormPage />} />

      {/* Protected routes */}
      <Route element={<ProtectedRoute />}>
        <Route element={<AppLayout />}>
          <Route index element={<Navigate to="/entities" replace />} />
          <Route path="/entities" element={<EntityList />} />
          <Route path="/entities/:entityId" element={<EntityDetail />} />
          <Route path="/entities/:entityId/records/new" element={<RecordForm />} />
          <Route path="/entities/:entityId/records/:recordId" element={<RecordForm />} />
          <Route path="/search" element={<SearchResults />} />

          {/* Settings */}
          <Route path="/settings/change-password" element={<ChangePasswordPage />} />
          <Route path="/settings/mfa" element={<MfaSetupPage />} />
          <Route path="/settings/api-keys" element={<ApiKeysPage />} />
          <Route path="/settings/subscription" element={<SubscriptionManagePage />} />

          {/* Admin */}
          <Route path="/admin/security-policy" element={<SecurityPolicyPage />} />
          <Route path="/admin/invitations" element={<UserInvitationsPage />} />
          <Route path="/admin/oauth-providers" element={<OAuthProvidersPage />} />
          <Route path="/admin/organizations" element={<OrganizationsPage />} />
          <Route path="/admin/cache" element={<CacheManagementPage />} />
          <Route path="/admin/events" element={<EventLogPage />} />
          <Route path="/admin/automation" element={<AutomationRulesPage />} />
          <Route path="/admin/approvals" element={<ApprovalsPage />} />
          <Route path="/admin/graphql" element={<GraphQLPlaygroundPage />} />
          <Route path="/admin/oql" element={<OqlConsolePage />} />
          <Route path="/admin/dashboards" element={<DashboardListPage />} />
          <Route path="/admin/dashboards/:dashboardId" element={<DashboardViewPage />} />
          <Route path="/admin/dashboards/:dashboardId/edit" element={<DashboardEditPage />} />
          <Route path="/admin/reports" element={<ReportsPage />} />
          <Route path="/admin/forms" element={<FormListPage />} />
          <Route path="/admin/forms/:formId/edit" element={<FormBuilderPage />} />
          <Route path="/admin/forms/:formId/responses" element={<FormResponsesPage />} />
          <Route path="/admin/documents" element={<DocumentListPage />} />
          <Route path="/admin/document-templates" element={<DocumentTemplateListPage />} />
          <Route path="/admin/signatures" element={<SignatureRequestsPage />} />
          {/* Phase 17: Enterprise Features */}
          <Route path="/admin/licenses" element={<LicenseListPage />} />
          <Route path="/admin/licenses/:id" element={<LicenseDetailPage />} />
          <Route path="/admin/portals" element={<PortalListPage />} />
          <Route path="/admin/portals/:id" element={<PortalDetailPage />} />
          <Route path="/admin/sandboxes" element={<SandboxListPage />} />
          <Route path="/admin/sandboxes/:id" element={<SandboxDetailPage />} />
          <Route path="/admin/sandboxes/:id/promote" element={<SandboxPromotionPage />} />
          <Route path="/admin/usage" element={<LicenseUsagePage />} />
          {/* Phase 20A: Infrastructure Configuration */}
          <Route path="/admin/infrastructure" element={<InfrastructureListPage />} />

          {/* Phase 18: Blueprint Visual Designer */}
          <Route path="/admin/blueprints" element={<BlueprintListPage />} />
          <Route path="/admin/blueprints/new" element={<BlueprintPage />} />
          <Route path="/admin/blueprints/:id" element={<BlueprintPage />} />

          {/* Phase 18: Developer Experience */}
          <Route path="/admin/webhooks" element={<WebhooksPage />} />
          <Route path="/developer" element={<DeveloperPortalPage />} />

          {/* Departments, Territories, Teams */}
          <Route path="/admin/departments" element={<DepartmentsPage />} />
          <Route path="/admin/territories" element={<TerritoriesPage />} />
          <Route path="/admin/teams" element={<TeamsPage />} />

          {/* E-Commerce Storefront */}
          <Route path="/store" element={<ProductListPage />} />
          <Route path="/store/products/:productId" element={<ProductDetailPage />} />
          <Route path="/store/category/:categoryId" element={<CategoryPage />} />
          <Route path="/store/cart" element={<CartPage />} />
          <Route path="/store/checkout" element={<CheckoutPage />} />
          <Route path="/store/order-confirmation" element={<OrderConfirmationPage />} />
          <Route path="/store/orders" element={<OrderHistoryPage />} />
          <Route path="/store/account" element={<AccountPage />} />
          {/* E-Commerce Admin */}
          <Route path="/store/admin" element={<StoreDashboardPage />} />
          <Route path="/store/admin/products" element={<ProductManagementPage />} />
          <Route path="/store/admin/orders" element={<OrderManagementPage />} />
          <Route path="/store/admin/customers" element={<CustomerManagementPage />} />
          <Route path="/store/admin/inventory" element={<InventoryPage />} />
        </Route>
      </Route>

      {/* Catch-all */}
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}

export default App;
