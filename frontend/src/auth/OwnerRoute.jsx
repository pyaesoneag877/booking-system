import { Navigate, Outlet } from "react-router-dom";
import { useAuth } from "./AuthContext";

export default function OwnerRoute() {
  const { user } = useAuth();
  return user.role === "OWNER" ? <Outlet /> : <Navigate to="/bookings" replace />;
}