import { useCallback, useEffect, useMemo, useState } from "react";
import FullCalendar from "@fullcalendar/react";
import dayGridPlugin from "@fullcalendar/react/daygrid";
import timeGridPlugin from "@fullcalendar/react/timegrid";
import listPlugin from "@fullcalendar/react/list";
import interactionPlugin from "@fullcalendar/react/interaction";
import themePlugin from "@fullcalendar/react/themes/classic";
import "@fullcalendar/react/skeleton.css";
import "@fullcalendar/react/themes/classic/theme.css";
import "@fullcalendar/react/themes/classic/palette.css";
import "../calendar.css";
import { api } from "../api/client";
import StatusBadge from "../components/StatusBadge";
import { formatRange } from "../utils/format";

const DAY_MS = 24 * 60 * 60 * 1000;
const STATUSES = ["PENDING", "CONFIRMED", "COMPLETED", "CANCELLED"];
const STATUS_COLORS = {
  PENDING: { color: "#bec5ff", contrast: "#3b2418" },
  CONFIRMED: { color: "#3b2418", contrast: "#f2e8da" },
  COMPLETED: { color: "#6b5546", contrast: "#f2e8da" },
  CANCELLED: { color: "#dcd2c4", contrast: "#3b2418" },
  NO_SHOW: { color: "#9b1c1c", contrast: "#f2e8da" },
};

const ACTIONS = {
  PENDING: [
    ["confirm", "Confirm"],
    ["cancel", "Cancel booking"],
  ],
  CONFIRMED: [
    ["complete", "Mark completed"],
    ["cancel", "Cancel booking"],
  ],
};

// the API returns bookings in pages: collect them all (at most 10 pages of 100)
async function fetchAllBookings(params) {
  const all = [];
  for (let page = 0; page < 10; page += 1) {
    const query = new URLSearchParams({ ...params, page: String(page), size: "100" });
    const result = await api(`/api/bookings?${query}`);
    all.push(...result.content);
    if (page + 1 >= result.totalPages) {
      break;
    }
  }
  return all;
}

export default function CalendarPage() {
  const [timeZone, setTimeZone] = useState("UTC");
  const [resources, setResources] = useState([]);
  const [customers, setCustomers] = useState([]);
  const [ready, setReady] = useState(false);

  const [range, setRange] = useState(null);
  const [resourceFilter, setResourceFilter] = useState("");
  const [showCancelled, setShowCancelled] = useState(false);
  const [bookings, setBookings] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [reloadKey, setReloadKey] = useState(0);

  const [selected, setSelected] = useState(null);
  const [busy, setBusy] = useState(false);

  // lookup data: the business time zone, resource names and customer names
  useEffect(() => {
    Promise.all([api("/api/organization"), api("/api/resources"), api("/api/customers")])
      .then(([organization, resourceList, customerList]) => {
        setTimeZone(organization.timeZone);
        setResources(resourceList);
        setCustomers(customerList);
        setReady(true);
      })
      .catch((err) => setError(err.message));
  }, []);

  // load the bookings that overlap the visible dates
  useEffect(() => {
    if (!range) {
      return undefined;
    }
    let cancelled = false;
    setLoading(true);
    const params = { from: range.from, to: range.to };
    if (resourceFilter) {
      params.resourceId = resourceFilter;
    }
    fetchAllBookings(params)
      .then((list) => {
        if (!cancelled) {
          setBookings(list);
          setError("");
        }
      })
      .catch((err) => {
        if (!cancelled) {
          setError(err.message);
        }
      })
      .finally(() => {
        if (!cancelled) {
          setLoading(false);
        }
      });
    return () => {
      cancelled = true;
    };
  }, [range, resourceFilter, reloadKey]);

  // Escape closes the booking dialog
  useEffect(() => {
    if (!selected) {
      return undefined;
    }
    const onKey = (event) => {
      if (event.key === "Escape") {
        setSelected(null);
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [selected]);

  const resourceNames = useMemo(
    () => Object.fromEntries(resources.map((resource) => [resource.id, resource.name])),
    [resources],
  );
  const customerById = useMemo(
    () => Object.fromEntries(customers.map((customer) => [customer.id, customer])),
    [customers],
  );

    const events = useMemo(
      () =>
        bookings
          .filter((booking) => showCancelled || booking.status !== "CANCELLED")
          .map((booking) => ({
            id: String(booking.id),
            title: `${resourceNames[booking.resourceId] ?? `#${booking.resourceId}`} - ${
              customerById[booking.customerId]?.fullName ?? `#${booking.customerId}`
            }`,
            start: booking.startTime,
            end: booking.endTime,
            color: STATUS_COLORS[booking.status].color,
            contrastColor: STATUS_COLORS[booking.status].contrast,
          })),
      [bookings, showCancelled, resourceNames, customerById],
    );

  const handleDatesSet = useCallback((info) => {
    // pad by one day on each side: the calendar shows business-local days, the API uses UTC
    const from = new Date(info.start.getTime() - DAY_MS).toISOString();
    const to = new Date(info.end.getTime() + DAY_MS).toISOString();
    setRange((previous) => (previous && previous.from === from && previous.to === to ? previous : { from, to }));
  }, []);

    const handleEventClick = useCallback(
      (info) => {
        const found = bookings.find((booking) => String(booking.id) === info.event.id);
        if (found) {
          setSelected(found);
        }
      },
      [bookings],
    );

  async function runAction(action) {
    if (action === "cancel" && !window.confirm("Cancel this booking?")) {
      return;
    }
    setBusy(true);
    try {
      await api(`/api/bookings/${selected.id}/${action}`, { method: "POST" });
      setSelected(null);
      setReloadKey((key) => key + 1);
    } catch (err) {
      setError(err.message);
      setSelected(null);
    } finally {
      setBusy(false);
    }
  }

  const customer = selected ? customerById[selected.customerId] : null;

  return (
    <div>
      <h1>Calendar</h1>

      <div className="card filters">
        <label>
          Resource
          <select value={resourceFilter} onChange={(e) => setResourceFilter(e.target.value)}>
            <option value="">All resources</option>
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
            checked={showCancelled}
            onChange={(e) => setShowCancelled(e.target.checked)}
          />
          Show cancelled
        </label>
        <span className="muted">Times in {timeZone}{loading ? " (loading...)" : ""}</span>
      </div>

      <div className="legend">
        {STATUSES.map((status) => (
          <StatusBadge key={status} status={status} />
        ))}
      </div>

      {error && <p className="error">{error}</p>}

      {ready && (
        <div className="calendar-wrap card">
            <FullCalendar
              plugins={[themePlugin, dayGridPlugin, timeGridPlugin, listPlugin, interactionPlugin]}
              initialView="timeGridWeek"
              timeZone={timeZone}
              nowIndicator
              headerToolbar={{
                left: "prev,next today",
                center: "title",
                right: "dayGridMonth,timeGridWeek,timeGridDay,listWeek",
              }}
              navLinks
              firstDay={1}
              height={700}
              scrollTime="08:00:00"
              allDaySlot={false}
              slotLabelFormat={{ hour: "2-digit", minute: "2-digit", hour12: false }}
              eventTimeFormat={{ hour: "2-digit", minute: "2-digit", hour12: false }}
              events={events}
              datesSet={handleDatesSet}
              eventClick={handleEventClick}
            />
        </div>
      )}

      {selected && (
        <div className="modal-backdrop" onClick={() => setSelected(null)}>
          <div
            className="card modal"
            role="dialog"
            aria-modal="true"
            onClick={(event) => event.stopPropagation()}
          >
            <h2>Booking #{selected.id}</h2>
            <dl className="detail-list">
              <dt>Status</dt>
              <dd>
                <StatusBadge status={selected.status} />
              </dd>
              <dt>Resource</dt>
              <dd>{resourceNames[selected.resourceId] ?? `#${selected.resourceId}`}</dd>
              <dt>When</dt>
              <dd>{formatRange(selected.startTime, selected.endTime, timeZone)}</dd>
              <dt>Customer</dt>
              <dd>
                {customer ? customer.fullName : `#${selected.customerId}`}
                {customer && (
                  <>
                    <br />
                    <span className="muted">
                      {customer.email}
                      {customer.phone ? `, ${customer.phone}` : ""}
                    </span>
                  </>
                )}
              </dd>
              {selected.notes && (
                <>
                  <dt>Notes</dt>
                  <dd>{selected.notes}</dd>
                </>
              )}
            </dl>
            <div className="actions">
            {(ACTIONS[selected.status] ?? [])
              .filter(([action]) => isAvailable(action, selected))
              .map(([action, label]) => (
                <button
                  key={action}
                  className={action === "cancel" ? "danger" : ""}
                  disabled={busy}
                  onClick={() => runAction(action)}
                >
                  {label}
                </button>
              ))}
              <button className="secondary" onClick={() => setSelected(null)}>
                Close
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}