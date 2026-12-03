import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { api } from "../api/client";
import StatusBadge from "../components/StatusBadge";
import { formatRange } from "../utils/format";

export default function PublicBookingStatusPage() {
  const { slug, reference } = useParams();
  const [business, setBusiness] = useState(null);
  const [booking, setBooking] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    Promise.all([
      api(`/api/public/${slug}`, { auth: false }),
      api(`/api/public/${slug}/bookings/${reference}`, { auth: false }),
    ])
      .then(([info, found]) => {
        setBusiness(info);
        setBooking(found);
      })
      .catch((err) =>
        setError(err.status === 404 ? "We could not find this booking." : err.message),
      )
      .finally(() => setLoading(false));
  }, [slug, reference]);

  async function handleCancel() {
    if (!window.confirm("Cancel this booking?")) {
      return;
    }
    setBusy(true);
    setError("");
    try {
      setBooking(
        await api(`/api/public/${slug}/bookings/${reference}/cancel`, {
          method: "POST",
          auth: false,
        }),
      );
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  if (loading) {
    return <p className="center">Loading...</p>;
  }
  if (!booking) {
    return (
      <div className="card">
        <p className="error">{error}</p>
        <Link to={`/b/${slug}`}>Back to the booking page</Link>
      </div>
    );
  }

  const canCancel = booking.status === "PENDING" || booking.status === "CONFIRMED";

  return (
    <div className="card">
      <h1>Your booking</h1>
      <p>
        <strong>{booking.resourceName}</strong>
        <br />
        {formatRange(booking.startTime, booking.endTime, business.timeZone)}
      </p>
      <p>
        Status: <StatusBadge status={booking.status} />
      </p>
      <p className="muted">Reference</p>
      <p className="reference">{booking.reference}</p>
      {error && <p className="error">{error}</p>}
      <div className="actions">
        {canCancel && (
          <button className="danger" disabled={busy} onClick={handleCancel}>
            {busy ? "Cancelling..." : "Cancel booking"}
          </button>
        )}
        <Link to={`/b/${slug}`}>Make another booking</Link>
      </div>
    </div>
  );
}