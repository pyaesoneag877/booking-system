import { Outlet } from "react-router-dom";

export default function PublicLayout() {
  return (
    <div>
      <header className="topbar">
        <strong>Online booking</strong>
      </header>
      <main className="container narrow">
        <Outlet />
      </main>
    </div>
  );
}