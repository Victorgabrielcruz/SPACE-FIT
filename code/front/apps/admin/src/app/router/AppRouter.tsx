import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AdminLayout } from '../layout/AdminLayout';
import { AuditPage } from '../../features/audit/AuditPage';
import { LoginPage } from '../../features/auth/LoginPage';
import { CategoriesPage } from '../../features/categories/CategoriesPage';
import { CustomerDetailPage } from '../../features/customers/CustomerDetailPage';
import { CustomersPage } from '../../features/customers/CustomersPage';
import { DashboardPage } from '../../features/dashboard/DashboardPage';
import { LabelsPage } from '../../features/labels/LabelsPage';
import { ProductFormPage } from '../../features/products/ProductFormPage';
import { ProductsPage } from '../../features/products/ProductsPage';
import { StockPage } from '../../features/stock/StockPage';
import { StorefrontContentPage } from '../../features/storefront-content/StorefrontContentPage';
import { UnavailablePage } from '../../features/unavailable/UnavailablePage';
import { RolesPage } from '../../features/users/RolesPage';
import { UserDetailPage } from '../../features/users/UserDetailPage';
import { UsersPage } from '../../features/users/UsersPage';
import { RequirePermission, RequireSession } from './guards';

export function AppRouter() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route element={<RequireSession />}>
          <Route element={<AdminLayout />}>
            <Route index element={<DashboardPage />} />
            <Route element={<RequirePermission permission="CATALOG_READ" />}>
              <Route path="products" element={<ProductsPage />} />
              <Route path="categories" element={<CategoriesPage />} />
              <Route path="labels" element={<LabelsPage />} />
              <Route element={<RequirePermission permission="PRODUCT_CREATE" />}>
                <Route path="products/new" element={<ProductFormPage />} />
              </Route>
              <Route element={<RequirePermission permission="PRODUCT_UPDATE" />}>
                <Route path="products/:productId/edit" element={<ProductFormPage />} />
              </Route>
            </Route>
            <Route element={<RequirePermission permission="STOCK_READ" />}>
              <Route path="stock" element={<StockPage />} />
              <Route path="stock/:variantId" element={<StockPage />} />
            </Route>
            <Route element={<RequirePermission permission="CUSTOMER_READ_ALL" />}>
              <Route path="customers" element={<CustomersPage />} />
              <Route path="customers/:customerId" element={<CustomerDetailPage />} />
            </Route>
            <Route element={<RequirePermission permission="USER_MANAGE" />}>
              <Route path="users" element={<UsersPage />} />
              <Route path="users/:userId" element={<UserDetailPage />} />
              <Route path="roles" element={<RolesPage />} />
            </Route>
            <Route element={<RequirePermission permission="AUDIT_READ" />}>
              <Route path="audit" element={<AuditPage />} />
            </Route>
            <Route element={<RequirePermission permission="STOREFRONT_CONTENT_READ" />}>
              <Route path="storefront-content" element={<StorefrontContentPage />} />
            </Route>
            <Route element={<RequirePermission permission="ORDER_READ_ALL" />}>
              <Route
                path="orders"
                element={
                  <UnavailablePage
                    module="Pedidos"
                    description="Lista, fulfillment e retirada preservam a composição do Stitch."
                  />
                }
              />
              <Route
                path="orders/:orderId"
                element={
                  <UnavailablePage
                    module="Detalhe do pedido"
                    description="Timeline, itens e validação de retirada aguardam contratos públicos."
                  />
                }
              />
            </Route>
            <Route element={<RequirePermission permission="SALE_CREATE" />}>
              <Route
                path="sales/new"
                element={
                  <UnavailablePage
                    module="Venda no balcão"
                    description="Busca e resumo visual implementados como fronteira sem mutações fictícias."
                  />
                }
              />
            </Route>
            <Route element={<RequirePermission permission="PAYMENT_READ" />}>
              <Route
                path="payments"
                element={
                  <UnavailablePage
                    module="Pagamentos"
                    description="Gestão e conciliação aguardam Controller público."
                  />
                }
              />
              <Route
                path="payments/:paymentId"
                element={
                  <UnavailablePage
                    module="Detalhe do pagamento"
                    description="Histórico e referência sem exposição de dados sensíveis."
                  />
                }
              />
            </Route>
            <Route element={<RequirePermission permission="REPORT_READ" />}>
              <Route
                path="reports"
                element={
                  <UnavailablePage
                    module="Relatórios"
                    description="Métricas financeiras e rankings aguardam Reporting público."
                  />
                }
              />
            </Route>
            <Route path="*" element={<Navigate to="/" replace />} />
          </Route>
        </Route>
      </Routes>
    </BrowserRouter>
  );
}
