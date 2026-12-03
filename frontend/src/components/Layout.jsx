import { NavLink, Outlet, useNavigate } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";

export default function Layout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  function handleLogout() {
    logout();
    navigate("/login");
  }

  return (
    <div>
      <header className="topbar">
        <strong>Booking System</strong>
        <nav>
          <NavLink to="/bookings">Bookings</NavLink>
          <NavLink to="/customers">Customers</NavLink>
          <NavLink to="/resources">Resources</NavLink>
        </nav>
        <div className="spacer" />
        <span className="muted">
          {user.fullName} ({user.role})
        </span>
        <button onClick={handleLogout}>
          Log out
        </button>
      </header>
      <main className="container">
        <Outlet />
      </main>
    </div>
  );
}