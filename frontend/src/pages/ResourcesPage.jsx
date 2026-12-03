import { useCallback, useEffect, useState } from "react";
import { api } from "../api/client";
import { useAuth } from "../auth/AuthContext";
import { Link } from "react-router-dom";

const TYPES = ["HOTEL_ROOM", "DOCTOR", "MEETING_ROOM"];
const EMPTY_FORM = { name: "", type: "MEETING_ROOM", description: "", capacity: "" };

export default function ResourcesPage() {
  const { user } = useAuth();
  const isOwner = user.role === "OWNER";

  const [resources, setResources] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [form, setForm] = useState(EMPTY_FORM);
  const [formError, setFormError] = useState("");
  const [saving, setSaving] = useState(false);

  const load = useCallback(async () => {
    try {
      setResources(await api("/api/resources"));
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
      await api("/api/resources", {
        method: "POST",
        body: {
          name: form.name,
          type: form.type,
          description: form.description || null,
          capacity: form.capacity ? Number(form.capacity) : null,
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

  async function handleDelete(resource) {
    if (!window.confirm(`Delete "${resource.name}"?`)) {
      return;
    }
    try {
      await api(`/api/resources/${resource.id}`, { method: "DELETE" });
      await load();
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <div>
      <h1>Resources</h1>
      {error && <p className="error">{error}</p>}

      {isOwner && (
        <form className="card" onSubmit={handleCreate}>
          <h2>Add a resource</h2>
          <div className="row">
            <label>
              Name
              <input value={form.name} onChange={update("name")} required />
            </label>
            <label>
              Type
              <select value={form.type} onChange={update("type")}>
                {TYPES.map((type) => (
                  <option key={type} value={type}>
                    {type}
                  </option>
                ))}
              </select>
            </label>
            <label>
              Capacity
              <input type="number" min="1" value={form.capacity} onChange={update("capacity")} />
            </label>
          </div>
          <label>
            Description
            <input value={form.description} onChange={update("description")} />
          </label>
          {formError && <p className="error">{formError}</p>}
          <button type="submit" disabled={saving}>
            {saving ? "Saving..." : "Add resource"}
          </button>
        </form>
      )}

      {loading ? (
        <p>Loading...</p>
      ) : resources.length === 0 ? (
        <p className="muted">No resources yet.</p>
      ) : (
        <table>
          <thead>
            <tr>
              <th>Name</th>
              <th>Type</th>
              <th>Capacity</th>
              <th>Description</th>
              {isOwner && <th />}
            </tr>
          </thead>
          <tbody>
            {resources.map((resource) => (
              <tr key={resource.id}>
                <td>{resource.name}</td>
                <td>{resource.type}</td>
                <td>{resource.capacity ?? "-"}</td>
                <td>{resource.description ?? ""}</td>
                {isOwner && (
                  <td>
                    <Link to={`/resources/${resource.id}/schedule`}>Schedule</Link>{" "}
                    <button className="danger" onClick={() => handleDelete(resource)}>
                      Delete
                    </button>
                  </td>
                )}
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </div>
  );
}