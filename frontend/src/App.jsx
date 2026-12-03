import { Navigate, Route, Routes } from "react-router-dom";
import ProtectedRoute from "./auth/ProtectedRoute";
import Layout from "./components/Layout";
import LoginPage from "./pages/LoginPage";
import RegisterPage from "./pages/RegisterPage";
import ResourcesPage from "./pages/ResourcesPage";
import BookingsPage from "./pages/BookingsPage";
import CustomersPage from "./pages/CustomersPage";

import PublicLayout from "./components/PublicLayout";
import PublicBookingPage from "./pages/PublicBookingPage";
import PublicBookingStatusPage from "./pages/PublicBookingStatusPage";

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />
        <Route element={<PublicLayout />}>
          <Route path="/b/:slug" element={<PublicBookingPage />} />
          <Route path="/b/:slug/booking/:reference" element={<PublicBookingStatusPage />} />
        </Route>
      <Route element={<ProtectedRoute />}>
        <Route element={<Layout />}>
        <Route path="/bookings" element={<BookingsPage />} />
        <Route path="/customers" element={<CustomersPage />} />
        <Route path="/resources" element={<ResourcesPage />} />
        </Route>
      </Route>
      <Route path="*" element={<Navigate to="/bookings" replace />} />
    </Routes>
  );
}