import { useCallback, useEffect, useState } from "react";
import { api } from "../api/client";

const EMPTY_FORM = { fullName: "", email: "", password: "" };

export default function StaffPage() {
  const [people, setPeople] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [form, setForm] = useState(EMPTY_FORM);
  const [formError, setFormError] = useState("");
  const [message, setMessage] = useState("");
  const [saving, setSaving] = useState(false);
  const [busyId, setBusyId] = useState(null);

  const load = useCallback(async () => {
    try {
      setPeople(await api("/api/staff"));
      setError("");
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  function update(field) {
    return (event) => setForm({ ...form, [field]: event.target.value });
  }

  async function handleCreate(event) {
    event.preventDefault();
    setFormError("");
    setMessage("");
    setSaving(true);
    try {
      await api("/api/staff", { method: "POST", body: form });
      setMessage(`Account created for ${form.email}. Give them the password; they can change it under their name at the top.`);
      setForm(EMPTY_FORM);
      await load();
    } catch (err) {
      const details = Object.values(err.fieldErrors ?? {}).join(" ");
      setFormError(details ? `${err.message}: ${details}` : err.message);
    } finally {
      setSaving(false);
    }
  }

  async function toggle(person) {
    setBusyId(person.id);
    try {
      await api(`/api/staff/${person.id}/${person.enabled ? "disable" : "enable"}`, { method: "PUT" });
      await load();
    } catch (err) {
      setError(err.message);
    } finally {
      setBusyId(null);
    }
  }

  return (
    <div>
      <h1>Staff</h1>
      {error && <p className="error">{error}</p>}

      <form className="card" onSubmit={handleCreate}>
        <h2>Add a staff member</h2>
        <p className="muted">Staff can manage bookings and customers, but not resources, staff or settings.</p>
        <div className="row">
          <label>
            Full name
            <input value={form.fullName} onChange={update("fullName")} required />
          </label>
          <label>
            Email
            <input type="email" value={form.email} onChange={update("email")} required />
          </label>
          <label>
            Password (at least 8 characters)
            <input
              type="password"
              value={form.password}
              onChange={update("password")}
              autoComplete="new-password"
              required
            />
          </label>
        </div>
        {formError && <p className="error">{formError}</p>}
        {message && <p className="success">{message}</p>}
        <button type="submit" disabled={saving}>
          {saving ? "Saving..." : "Add staff member"}
        </button>
      </form>

      {loading ? (
        <p>Loading...</p>
      ) : (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Name</th>
                <th>Email</th>
                <th>Role</th>
                <th>Status</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {people.map((person) => (
                <tr key={person.id}>
                  <td>{person.fullName}</td>
                  <td>{person.email}</td>
                  <td>
                    <span className="badge badge-completed">{person.role}</span>
                  </td>
                  <td>{person.enabled ? "Active" : "Disabled"}</td>
                  <td>
                    {person.role === "STAFF" && (
                      <button
                        className={person.enabled ? "danger" : ""}
                        disabled={busyId === person.id}
                        onClick={() => toggle(person)}
                      >
                        {person.enabled ? "Disable" : "Enable"}
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      <p className="muted">
        Disabling an account blocks new logins. A token that was already issued stays valid until it
        expires (up to 60 minutes).
      </p>
    </div>
  );
}