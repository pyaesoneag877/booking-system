import { Link, Outlet, useNavigate } from "react-router-dom";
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
          <Link to="/resources">Resources</Link>
        </nav>
        <div className="spacer" />
        <span className="muted">
          {user.fullName} ({user.role})
        </span>
        <button className="secondary" onClick={handleLogout}>
          Log out
        </button>
      </header>
      <main className="container">
        <Outlet />
      </main>
    </div>
  );
}