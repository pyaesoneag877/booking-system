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
              <NavLink to="/calendar">Calendar</NavLink>
              <NavLink to="/bookings">Bookings</NavLink>
              <NavLink to="/customers">Customers</NavLink>
              <NavLink to="/resources">Resources</NavLink>
            {user.role === "OWNER" && <NavLink to="/staff">Staff</NavLink>}
            {user.role === "OWNER" && <NavLink to="/settings">Settings</NavLink>}
            {user.role === "OWNER" && <NavLink to="/dashboard">Dashboard</NavLink>}
        </nav>
        <div className="spacer" />
        <NavLink to="/account">
          {user.fullName} ({user.role})
        </NavLink>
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