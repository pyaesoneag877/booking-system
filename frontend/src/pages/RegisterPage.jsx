import { useState } from "react";
import { Link, Navigate, useNavigate } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";

export default function RegisterPage() {
  const { user, register } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState({
    organizationName: "",
    fullName: "",
    email: "",
    password: "",
  });
  const [error, setError] = useState("");
  const [fieldErrors, setFieldErrors] = useState({});
  const [busy, setBusy] = useState(false);

  if (user) {
    return <Navigate to="/resources" replace />;
  }

  function update(field) {
    return (event) => setForm({ ...form, [field]: event.target.value });
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setError("");
    setFieldErrors({});
    setBusy(true);
    try {
      await register(form);
      navigate("/resources");
    } catch (err) {
      setError(err.message);
      setFieldErrors(err.fieldErrors ?? {});
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="auth-card">
      <h1>Create your business account</h1>
      <form onSubmit={handleSubmit}>
        <label>
          Business name
          <input value={form.organizationName} onChange={update("organizationName")} autoComplete="organization" required />

        </label>
        <label>
          Your name
          <input value={form.fullName} onChange={update("fullName")} autoComplete="name" required />

        </label>
        <label>
          Email
          <input type="email" value={form.email} onChange={update("email")} autoComplete="email" required />

        </label>
        <label>
          Password (at least 8 characters)
          <input type="password" value={form.password} onChange={update("password")} autoComplete="new-password" required />

        </label>
        {error && <p className="error">{error}</p>}
        {Object.entries(fieldErrors).map(([field, message]) => (
          <p className="error" key={field}>
            {field}: {message}
          </p>
        ))}
        <button type="submit" disabled={busy}>
          {busy ? "Creating..." : "Create account"}
        </button>
      </form>
      <p className="muted">
        Already have an account? <Link to="/login">Log in</Link>
      </p>
    </div>
  );
}