import { useState } from "react";
import { api } from "../api/client";
import { useAuth } from "../auth/AuthContext";

const EMPTY_FORM = { currentPassword: "", newPassword: "", confirmPassword: "" };

export default function AccountPage() {
  const { user } = useAuth();
  const [form, setForm] = useState(EMPTY_FORM);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState(false);

  function update(field) {
    return (event) => setForm({ ...form, [field]: event.target.value });
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setError("");
    setMessage("");
    if (form.newPassword !== form.confirmPassword) {
      setError("The new passwords do not match.");
      return;
    }
    setBusy(true);
    try {
      await api("/api/auth/change-password", {
        method: "POST",
        body: { currentPassword: form.currentPassword, newPassword: form.newPassword },
      });
      setForm(EMPTY_FORM);
      setMessage("Password changed.");
    } catch (err) {
      const details = Object.values(err.fieldErrors ?? {}).join(" ");
      setError(details ? `${err.message}: ${details}` : err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div>
      <h1>My account</h1>
      <div className="card">
        <p>
          <strong>{user.fullName}</strong>
          <br />
          {user.email}
          <br />
          <span className="muted">Role: {user.role}</span>
        </p>
      </div>

      <form className="card" onSubmit={handleSubmit}>
        <h2>Change password</h2>
        <label>
          Current password
          <input
            type="password"
            value={form.currentPassword}
            onChange={update("currentPassword")}
            autoComplete="current-password"
            required
          />
        </label>
        <div className="row">
          <label>
            New password (at least 8 characters)
            <input
              type="password"
              value={form.newPassword}
              onChange={update("newPassword")}
              autoComplete="new-password"
              required
            />
          </label>
          <label>
            Repeat new password
            <input
              type="password"
              value={form.confirmPassword}
              onChange={update("confirmPassword")}
              autoComplete="new-password"
              required
            />
          </label>
        </div>
        {error && <p className="error">{error}</p>}
        {message && <p className="success">{message}</p>}
        <button type="submit" disabled={busy}>
          {busy ? "Saving..." : "Change password"}
        </button>
      </form>
    </div>
  );
}