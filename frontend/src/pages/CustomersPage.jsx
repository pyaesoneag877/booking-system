import { useCallback, useEffect, useState } from "react";
import { api } from "../api/client";

const EMPTY_FORM = { fullName: "", email: "", phone: "" };

export default function CustomersPage() {
  const [customers, setCustomers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [form, setForm] = useState(EMPTY_FORM);
  const [formError, setFormError] = useState("");
  const [saving, setSaving] = useState(false);

  const load = useCallback(async () => {
    try {
      setCustomers(await api("/api/customers"));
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
    setSaving(true);
    try {
      await api("/api/customers", {
        method: "POST",
        body: {
          fullName: form.fullName,
          email: form.email,
          phone: form.phone || null,
        },
      });
      setForm(EMPTY_FORM);
      await load();
    } catch (err) {
      const details = Object.values(err.fieldErrors ?? {}).join(" ");
      setFormError(details ? `${err.message}: ${details}` : err.message);
    } finally {
      setSaving(false);
    }
  }

  return (
    <div>
      <h1>Customers</h1>
      {error && <p className="error">{error}</p>}

      <form className="card" onSubmit={handleCreate}>
        <h2>Add a customer</h2>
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
            Phone
            <input value={form.phone} onChange={update("phone")} />
          </label>
        </div>
        {formError && <p className="error">{formError}</p>}
        <button type="submit" disabled={saving}>
          {saving ? "Saving..." : "Add customer"}
        </button>
      </form>

      {loading ? (
        <p>Loading...</p>
      ) : customers.length === 0 ? (
        <p className="muted">No customers yet.</p>
      ) : (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Name</th>
                <th>Email</th>
                <th>Phone</th>
              </tr>
            </thead>
            <tbody>
              {customers.map((customer) => (
                <tr key={customer.id}>
                  <td>{customer.fullName}</td>
                  <td>{customer.email}</td>
                  <td>{customer.phone ?? ""}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}