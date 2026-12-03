import { useCallback, useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { api } from "../api/client";
import SlotPicker from "../components/SlotPicker";
import StatusBadge from "../components/StatusBadge";
import { formatRange } from "../utils/format";

const EMPTY_FORM = { customerName: "", customerEmail: "", customerPhone: "", notes: "" };

export default function PublicBookingPage() {
  const { slug } = useParams();
  const [business, setBusiness] = useState(null);
  const [resources, setResources] = useState([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState("");

  const [resourceId, setResourceId] = useState("");
  const [slot, setSlot] = useState(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [refreshKey, setRefreshKey] = useState(0);
  const [booked, setBooked] = useState(null);

  useEffect(() => {
    Promise.all([
      api(`/api/public/${slug}`, { auth: false }),
      api(`/api/public/${slug}/resources`, { auth: false }),
    ])
      .then(([info, list]) => {
        setBusiness(info);
        setResources(list);
      })
      .catch((err) =>
        setLoadError(err.status === 404 ? "This booking page does not exist." : err.message),
      )
      .finally(() => setLoading(false));
  }, [slug]);

  const fetchAvailability = useCallback(
    (date, duration) =>
      api(
        `/api/public/${slug}/resources/${resourceId}/availability` +
          `?date=${date}&durationMinutes=${duration}&stepMinutes=30`,
        { auth: false },
      ),
    [slug, resourceId],
  );

  function update(field) {
    return (event) => setForm({ ...form, [field]: event.target.value });
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setError("");
    setBusy(true);
    try {
      const result = await api(`/api/public/${slug}/bookings`, {
        method: "POST",
        auth: false,
        body: {
          resourceId,
          customerName: form.customerName,
          customerEmail: form.customerEmail,
          customerPhone: form.customerPhone || null,
          startTime: slot.startTime,
          endTime: slot.endTime,
          notes: form.notes || null,
        },
      });
      setBooked(result);
    } catch (err) {
      const details = Object.values(err.fieldErrors ?? {}).join(" ");
      setError(details ? `${err.message}: ${details}` : err.message);
      if (err.status === 409) {
        setRefreshKey((key) => key + 1); // somebody took the slot: reload the free times
      }
    } finally {
      setBusy(false);
    }
  }

  function bookAnother() {
    setBooked(null);
    setSlot(null);
    setForm(EMPTY_FORM);
    setError("");
    setRefreshKey((key) => key + 1);
  }

  if (loading) {
    return <p className="center">Loading...</p>;
  }
  if (loadError) {
    return <p className="center error">{loadError}</p>;
  }

  if (booked) {
    return (
      <div className="card">
        <h1>Request received</h1>
        <p>
          <strong>{booked.resourceName}</strong>
          <br />
          {formatRange(booked.startTime, booked.endTime, business.timeZone)}
        </p>
        <p>
          Status: <StatusBadge status={booked.status} />
        </p>
        <p>Your booking reference:</p>
        <p className="reference">{booked.reference}</p>
        <p className="muted">
          Keep this reference. You need it to check or cancel your booking. The business will
          confirm your request.
        </p>
        <p className="muted">A confirmation email is on its way to {form.customerEmail}.</p>

        <div className="actions">
          <Link to={`/b/${slug}/booking/${booked.reference}`}>View or cancel this booking</Link>
          <button onClick={bookAnother}>Book another time</button>
        </div>
      </div>
    );
  }

  const selectedResource = resources.find((resource) => resource.id === resourceId);

  return (
    <div>
      <h1>{business.name}</h1>
      <p className="muted">Book online. Times are shown in {business.timeZone}.</p>

      {resources.length === 0 ? (
        <p className="muted">Nothing is available for online booking yet.</p>
      ) : (
        <>
          <div className="card">
            <h2>1. Choose what to book</h2>
            <div className="resource-list">
              {resources.map((resource) => (
                <button
                  type="button"
                  key={resource.id}
                  className={`resource-option${resource.id === resourceId ? " selected" : ""}`}
                  onClick={() => setResourceId(resource.id)}
                >
                  <strong>{resource.name}</strong>
                  <br />
                  <span className="muted">
                    {resource.type}
                    {resource.capacity ? `, up to ${resource.capacity}` : ""}
                  </span>
                  {resource.description && (
                    <>
                      <br />
                      <span>{resource.description}</span>
                    </>
                  )}
                </button>
              ))}
            </div>
          </div>

          {resourceId && (
            <div className="card">
              <h2>2. Pick a time</h2>
              <SlotPicker
                fetchAvailability={fetchAvailability}
                selectedSlot={slot}
                onSelect={setSlot}
                refreshKey={refreshKey}
              />
            </div>
          )}

          {slot && (
            <form className="card" onSubmit={handleSubmit}>
              <h2>3. Your details</h2>
              <p className="summary">
                <strong>{selectedResource?.name}</strong>:{" "}
                {formatRange(slot.startTime, slot.endTime, business.timeZone)}
              </p>
              <label>
                Your name
                <input
                  value={form.customerName}
                  onChange={update("customerName")}
                  autoComplete="name"
                  required
                />
              </label>
              <div className="row">
                <label>
                  Email
                  <input
                    type="email"
                    value={form.customerEmail}
                    onChange={update("customerEmail")}
                    autoComplete="email"
                    required
                  />
                </label>
                <label>
                  Phone (optional)
                  <input
                    value={form.customerPhone}
                    onChange={update("customerPhone")}
                    autoComplete="tel"
                  />
                </label>
              </div>
              <label>
                Notes (optional)
                <input value={form.notes} onChange={update("notes")} />
              </label>
              {error && <p className="error">{error}</p>}
              <button type="submit" disabled={busy}>
                {busy ? "Booking..." : "Request booking"}
              </button>
            </form>
          )}
        </>
      )}
    </div>
  );
}