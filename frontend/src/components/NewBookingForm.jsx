import { useCallback, useState } from "react";
import { Link } from "react-router-dom";
import { api } from "../api/client";
import SlotPicker from "./SlotPicker";
import { formatRange } from "../utils/format";

export default function NewBookingForm({ resources, customers, timeZone, onCreated, onClose }) {
  const bookable = resources.filter((resource) => resource.active);
  const [resourceId, setResourceId] = useState("");
  const [customerId, setCustomerId] = useState("");
  const [slot, setSlot] = useState(null);
  const [notes, setNotes] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [refreshKey, setRefreshKey] = useState(0);

  const fetchAvailability = useCallback(
    (date, duration) =>
      api(
        `/api/resources/${resourceId}/availability` +
          `?date=${date}&durationMinutes=${duration}&stepMinutes=30`,
      ),
    [resourceId],
  );

  async function handleSubmit(event) {
    event.preventDefault();
    setError("");
    setBusy(true);
    try {
      await api("/api/bookings", {
        method: "POST",
        body: {
          resourceId: Number(resourceId),
          customerId: Number(customerId),
          startTime: slot.startTime,
          endTime: slot.endTime,
          notes: notes || null,
        },
      });
      await onCreated();
    } catch (err) {
      setError(err.message);
      if (err.status === 409) {
        setRefreshKey((key) => key + 1);
      }
    } finally {
      setBusy(false);
    }
  }

  if (customers.length === 0) {
    return (
      <div className="card">
        <p>
          You need a customer first. <Link to="/customers">Add a customer</Link>.
        </p>
        <button className="secondary" onClick={onClose}>
          Close
        </button>
      </div>
    );
  }

  return (
    <form className="card" onSubmit={handleSubmit}>
      <h2>New booking</h2>
      <div className="row">
        <label>
          Resource
          <select value={resourceId} onChange={(e) => setResourceId(e.target.value)} required>
            <option value="">Choose...</option>
            {bookable.map((resource) => (
              <option key={resource.id} value={resource.id}>
                {resource.name}
              </option>
            ))}
          </select>
        </label>
        <label>
          Customer
          <select value={customerId} onChange={(e) => setCustomerId(e.target.value)} required>
            <option value="">Choose...</option>
            {customers.map((customer) => (
              <option key={customer.id} value={customer.id}>
                {customer.fullName}
              </option>
            ))}
          </select>
        </label>
      </div>

      {resourceId && (
        <SlotPicker
          fetchAvailability={fetchAvailability}
          selectedSlot={slot}
          onSelect={setSlot}
          refreshKey={refreshKey}
        />
      )}

      {slot && (
        <>
          <p className="summary">{formatRange(slot.startTime, slot.endTime, timeZone)}</p>
          <label>
            Notes (optional)
            <input value={notes} onChange={(e) => setNotes(e.target.value)} />
          </label>
        </>
      )}

      {error && <p className="error">{error}</p>}
      <div className="actions">
        <button type="submit" disabled={busy || !slot || !customerId}>
          {busy ? "Saving..." : "Create booking"}
        </button>
        <button type="button" className="secondary" onClick={onClose}>
          Close
        </button>
      </div>
    </form>
  );
}