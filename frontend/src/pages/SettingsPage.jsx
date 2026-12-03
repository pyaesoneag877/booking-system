import { useEffect, useMemo, useState } from "react";
import { api } from "../api/client";

export default function SettingsPage() {
  const [organization, setOrganization] = useState(null);
  const [timeZone, setTimeZone] = useState("");
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  const [saving, setSaving] = useState(false);
  const [copied, setCopied] = useState(false);

  const zones = useMemo(() => {
    const list = typeof Intl.supportedValuesOf === "function" ? Intl.supportedValuesOf("timeZone") : [];
    return list.includes("UTC") ? list : ["UTC", ...list];
  }, []);

  useEffect(() => {
    api("/api/organization")
      .then((data) => {
        setOrganization(data);
        setTimeZone(data.timeZone);
      })
      .catch((err) => setError(err.message));
  }, []);

  async function handleSave(event) {
    event.preventDefault();
    setError("");
    setMessage("");
    setSaving(true);
    try {
      const updated = await api("/api/organization/time-zone", {
        method: "PUT",
        body: { timeZone: timeZone.trim() },
      });
      setOrganization(updated);
      setTimeZone(updated.timeZone);
      setMessage("Time zone saved.");
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  }

  function useBrowserZone() {
    setTimeZone(Intl.DateTimeFormat().resolvedOptions().timeZone);
  }

  async function copyLink(url) {
    try {
      await navigator.clipboard.writeText(url);
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    } catch {
      setError("Could not copy. Select the link and copy it by hand.");
    }
  }

  if (!organization) {
    return error ? <p className="error">{error}</p> : <p>Loading...</p>;
  }

  const publicUrl = `${window.location.origin}/b/${organization.slug}`;

  return (
    <div>
      <h1>Settings</h1>

      <div className="card">
        <h2>{organization.name}</h2>
        <p className="muted">Public booking page, to share with your customers:</p>
        <div className="copy-box">
          <a href={publicUrl} target="_blank" rel="noreferrer">
            {publicUrl}
          </a>
          <button className="secondary" onClick={() => copyLink(publicUrl)}>
            {copied ? "Copied" : "Copy link"}
          </button>
        </div>
      </div>

      <form className="card" onSubmit={handleSave}>
        <h2>Time zone</h2>
        <p className="muted">
          Working hours and free times follow this time zone. Set it before you enter working hours,
          because changing it later moves the opening times with it.
        </p>
        <div className="inline-form">
          <label>
            Time zone (type to search, for example Asia/Yangon)
            <input
              list="zone-list"
              value={timeZone}
              onChange={(e) => setTimeZone(e.target.value)}
              required
            />
            <datalist id="zone-list">
              {zones.map((zone) => (
                <option key={zone} value={zone} />
              ))}
            </datalist>
          </label>
          <button type="button" className="secondary" onClick={useBrowserZone}>
            Use my browser's time zone
          </button>
          <button type="submit" disabled={saving}>
            {saving ? "Saving..." : "Save"}
          </button>
        </div>
        {error && <p className="error">{error}</p>}
        {message && <p className="success">{message}</p>}
      </form>
    </div>
  );
}