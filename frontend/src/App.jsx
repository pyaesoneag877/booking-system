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
import OwnerRoute from "./auth/OwnerRoute";
import AccountPage from "./pages/AccountPage";
import SchedulePage from "./pages/SchedulePage";
import SettingsPage from "./pages/SettingsPage";
import StaffPage from "./pages/StaffPage";
import CalendarPage from "./pages/CalendarPage";
import DashboardPage from "./pages/DashboardPage";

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
            <Route path="/account" element={<AccountPage />} />
            <Route path="/calendar" element={<CalendarPage />} />
            <Route element={<OwnerRoute />}>
                <Route path="/staff" element={<StaffPage />} />
                <Route path="/settings" element={<SettingsPage />} />
                <Route path="/dashboard" element={<DashboardPage />} />
                <Route path="/resources/:resourceId/schedule" element={<SchedulePage />} />
            </Route>
        </Route>
      </Route>
      <Route path="*" element={<Navigate to="/bookings" replace />} />
    </Routes>
  );
}