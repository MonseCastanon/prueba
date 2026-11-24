import { Navigate, Route, Routes } from 'react-router-dom'
import { LoginPage } from '../../features/auth/pages/LoginPage'
import { RegisterPage } from '../../features/auth/pages/RegisterPage'
import { CatalogPage } from '../../features/catalog/pages/CatalogPage'
import { ProductDetailPage } from '../../features/catalog/pages/ProductDetailPage'
import { HistoryPage } from '../../features/history/pages/HistoryPage'
import { ProfilePage } from '../../features/profile/pages/ProfilePage'
import { CheckoutPage } from '../../features/purchase/pages/CheckoutPage'
import { MainLayout } from '../../shared/layouts/MainLayout'
import { AuthGuard } from '../guards/AuthGuard'

export function AppRouter() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/registro" element={<RegisterPage />} />
      <Route
        path="/catalogo"
        element={
          <AuthGuard>
            <MainLayout>
              <CatalogPage />
            </MainLayout>
          </AuthGuard>
        }
      />
      <Route
        path="/catalogo/:idProducto"
        element={
          <AuthGuard>
            <MainLayout>
              <ProductDetailPage />
            </MainLayout>
          </AuthGuard>
        }
      />
      <Route
        path="/checkout/:idProducto"
        element={
          <AuthGuard>
            <MainLayout>
              <CheckoutPage />
            </MainLayout>
          </AuthGuard>
        }
      />
      <Route
        path="/historial"
        element={
          <AuthGuard>
            <MainLayout>
              <HistoryPage />
            </MainLayout>
          </AuthGuard>
        }
      />
      <Route
        path="/perfil"
        element={
          <AuthGuard>
            <MainLayout>
              <ProfilePage />
            </MainLayout>
          </AuthGuard>
        }
      />
      <Route path="*" element={<Navigate to="/catalogo" replace />} />
    </Routes>
  )
}
