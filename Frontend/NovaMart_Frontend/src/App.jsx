import { Route, Routes } from 'react-router-dom'
import StoreLayout from './components/StoreLayout.jsx'
import HomePage from './pages/HomePage.jsx'
import CatalogPage from './pages/CatalogPage.jsx'
import ProductPage from './pages/ProductPage.jsx'
import CartPage from './pages/CartPage.jsx'
import CheckoutPage from './pages/CheckoutPage.jsx'
import AdminPage from './pages/AdminPage.jsx'
import AuthPage from './pages/AuthPage.jsx'
import AccountPage from './pages/AccountPage.jsx'
import { AuthSessionMonitor, RequireAdmin, RequireCustomer } from './components/AuthSession.jsx'
import OrdersPage, { CustomerOrderPage } from './pages/OrdersPage.jsx'
import { isDemoMode } from './services/apiClient'
import './auth.css'
import './commerce.css'
import NotFoundPage from './pages/NotFoundPage.jsx'

export default function App() {
  return (
    <>
      <AuthSessionMonitor/>
      <Routes>
        <Route element={<StoreLayout />}>
          <Route path="/" element={<HomePage />} />
          <Route path="/san-pham" element={<CatalogPage />} />
          <Route path="/san-pham/:slug" element={<ProductPage />} />
          <Route path="/gio-hang" element={<CartPage />} />
          <Route path="/thanh-toan" element={<RequireCustomer allowDemo><CheckoutPage/></RequireCustomer>}/>
          <Route path="/don-hang" element={<RequireCustomer><OrdersPage/></RequireCustomer>}/>
          <Route path="/don-hang/:id" element={<RequireCustomer><CustomerOrderPage/></RequireCustomer>}/>
          <Route path="/dang-nhap" element={<AuthPage key="login"/>}/>
          <Route path="/dang-ky" element={<AuthPage key="register" registering/>}/>
          <Route path="/tai-khoan" element={<AccountPage/>}/>
        </Route>
        <Route path="/admin" element={<RequireAdmin><AdminPage/></RequireAdmin>}/>
        {isDemoMode && <Route path="/admin-demo" element={<AdminPage/>}/>}
        <Route path="*" element={<NotFoundPage />} />
      </Routes>
    </>
  )
}
