import { useCallback, useEffect, useMemo, useState } from "react";
import { api } from "../api/client";
import StatusBadge from "../components/StatusBadge";
import { formatRange } from "../utils/format";
import NewBookingForm from "../components/NewBookingForm";

const STATUSES = ["PENDING", "CONFIRMED", "COMPLETED", "CANCELLED"];
const PAGE_SIZE = 10;

// which buttons a booking gets, depending on its status
const ACTIONS = {
  PENDING: [
    ["confirm", "Confirm"],
    ["cancel", "Cancel"],
  ],
  CONFIRMED: [
    ["complete", "Complete"],
    ["no-show", "No-show"],
    ["cancel", "Cancel"],
  ],
};

// "no-show" only makes sense once the booking has started
function isAvailable(action, booking) {
  return action !== "no-show" || new Date(booking.startTime) <= new Date();
}

export default function BookingsPage() {
  const [timeZone, setTimeZone] = useState("UTC");
  const [resources, setResources] = useState([]);
  const [customers, setCustomers] = useState([]);
  const [filters, setFilters] = useState({ status: "", resourceId: "", upcomingOnly: true });
  const [page, setPage] = useState(0);
  const [data, setData] = useState({ content: [], totalElements: 0, totalPages: 0 });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [busyId, setBusyId] = useState(null);

  const [slug, setSlug] = useState("");
  const [showForm, setShowForm] = useState(false);

  // data used to show names instead of ids
  useEffect(() => {
    Promise.all([api("/api/organization"), api("/api/resources"), api("/api/customers")])
      .then(([organization, resourceList, customerList]) => {
        setTimeZone(organization.timeZone);
        setSlug(organization.slug);
        setResources(resourceList);
        setCustomers(customerList);
      })
      .catch((err) => setError(err.message));
  }, []);

  const resourceNames = useMemo(
    () => Object.fromEntries(resources.map((resource) => [resource.id, resource.name])),
    [resources],
  );
  const customerNames = useMemo(
    () => Object.fromEntries(customers.map((customer) => [customer.id, customer.fullName])),
    [customers],
  );

  const loadBookings = useCallback(async () => {
    const params = new URLSearchParams({ page: String(page), size: String(PAGE_SIZE) });
    if (filters.status) {
      params.set("status", filters.status);
    }
    if (filters.resourceId) {
      params.set("resourceId", filters.resourceId);
    }
    if (filters.upcomingOnly) {
      params.set("from", new Date().toISOString());
    }
    try {
      setData(await api(`/api/bookings?${params}`));
      setError("");
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }, [page, filters]);

  useEffect(() => {
    loadBookings();
  }, [loadBookings]);

  function changeFilter(field, value) {
    setFilters({ ...filters, [field]: value });
    setPage(0);
  }

  async function runAction(booking, action) {
    if (action === "cancel" && !window.confirm("Cancel this booking?")) {
      return;
    }
    setBusyId(booking.id);
    try {
      await api(`/api/bookings/${booking.id}/${action}`, { method: "POST" });
      await loadBookings();
    } catch (err) {
      setError(err.message);
    } finally {
      setBusyId(null);
    }
  }

  return (
    <div>
            <div className="page-header">
              <h1>Bookings</h1>
              <button onClick={() => setShowForm(!showForm)}>
                {showForm ? "Close" : "New booking"}
              </button>
            </div>

            {slug && (
              <p className="muted">
                Public booking page:{" "}
                <a href={`/b/${slug}`} target="_blank" rel="noreferrer">
                  {`${window.location.origin}/b/${slug}`}
                </a>
              </p>
            )}

            {showForm && (
              <NewBookingForm
                resources={resources}
                customers={customers}
                timeZone={timeZone}
                onClose={() => setShowForm(false)}
                onCreated={async () => {
                  setShowForm(false);
                  await loadBookings();
                }}
              />
            )}

      <div className="card filters">
        <label>
          Status
          <select value={filters.status} onChange={(e) => changeFilter("status", e.target.value)}>
            <option value="">All</option>
            {STATUSES.map((status) => (
              <option key={status} value={status}>
                {status}
              </option>
            ))}
          </select>
        </label>
        <label>
          Resource
          <select value={filters.resourceId} onChange={(e) => changeFilter("resourceId", e.target.value)}>
            <option value="">All</option>
            {resources.map((resource) => (
              <option key={resource.id} value={resource.id}>
                {resource.name}
              </option>
            ))}
          </select>
        </label>
        <label className="inline">
          <input
            type="checkbox"
            checked={filters.upcomingOnly}
            onChange={(e) => changeFilter("upcomingOnly", e.target.checked)}
          />
          Upcoming only
        </label>
      </div>

      {error && <p className="error">{error}</p>}

      {loading ? (
        <p>Loading...</p>
      ) : data.content.length === 0 ? (
        <p className="muted">No bookings found.</p>
      ) : (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>When ({timeZone})</th>
                <th>Resource</th>
                <th>Customer</th>
                <th>Status</th>
                <th>Notes</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {data.content.map((booking) => (
                <tr key={booking.id}>
                  <td>{formatRange(booking.startTime, booking.endTime, timeZone)}</td>
                  <td>{resourceNames[booking.resourceId] ?? `#${booking.resourceId}`}</td>
                  <td>{customerNames[booking.customerId] ?? `#${booking.customerId}`}</td>
                  <td>
                    <StatusBadge status={booking.status} />
                  </td>
                  <td>{booking.notes ?? ""}</td>
                  <td>
                    {(ACTIONS[booking.status] ?? [])
                      .filter(([action]) => isAvailable(action, booking))
                      .map(([action, label]) => (
                      <button
                        key={action}
                        className={action === "cancel" ? "danger" : ""}
                        disabled={busyId === booking.id}
                        onClick={() => runAction(booking, action)}
                      >
                        {label}
                      </button>
                    ))}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {(data.totalPages > 0 || page > 0) && (
        <div className="pagination">
          <button className="secondary" disabled={page === 0} onClick={() => setPage(page - 1)}>
            Previous
          </button>
          <span className="muted">
            Page {page + 1} of {Math.max(data.totalPages, 1)} ({data.totalElements} bookings)
          </span>
          <button
            className="secondary"
            disabled={page + 1 >= data.totalPages}
            onClick={() => setPage(page + 1)}
          >
            Next
          </button>
        </div>
      )}
    </div>
  );
}