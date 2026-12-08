import { useEffect, useMemo, useState } from "react";
import { api } from "../api/client";
import BarChart from "../components/BarChart";
import HBarList from "../components/HBarList";
import StatusBadge from "../components/StatusBadge";

function addDays(dateString, days) {
  const date = new Date(`${dateString}T00:00:00Z`);
  date.setUTCDate(date.getUTCDate() + days);
  return date.toISOString().slice(0, 10);
}

function percent(value) {
  return value === null || value === undefined ? "-" : `${value}%`;
}

function pad(hour) {
  return String(hour).padStart(2, "0");
}

export default function DashboardPage() {
  const [applied, setApplied] = useState({ from: "", to: "" });
  const [inputs, setInputs] = useState({ from: "", to: "" });
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let cancelled = false;
    const params = new URLSearchParams();
    if (applied.from) {
      params.set("from", applied.from);
    }
    if (applied.to) {
      params.set("to", applied.to);
    }
    setLoading(true);
    api(`/api/stats/dashboard?${params}`)
      .then((result) => {
        if (cancelled) {
          return;
        }
        setData(result);
        setError("");
        setInputs({ from: result.from, to: result.to });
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
  }, [applied]);

  function applyPreset(days) {
    const today = new Date().toLocaleDateString("en-CA", { timeZone: data?.timeZone ?? "UTC" });
    setApplied({ from: addDays(today, -(days - 1)), to: today });
  }

  function applyInputs(event) {
    event.preventDefault();
    setApplied({ ...inputs });
  }

  const dailyData = useMemo(
    () =>
      data
        ? data.daily.map((day) => ({
            key: day.date,
            label: day.date.slice(5),
            value: day.active,
            extra: day.cancelled,
            tooltip: `${day.date}: ${day.active} bookings, ${day.cancelled} cancelled`,
          }))
        : [],
    [data],
  );

  const hourData = useMemo(() => {
    if (!data) {
      return [];
    }
    const used = data.byHour.filter((item) => item.bookings > 0).map((item) => item.hour);
    if (used.length === 0) {
      return [];
    }
    const first = Math.max(0, Math.min(...used) - 1);
    const last = Math.min(23, Math.max(...used) + 1);
    return data.byHour
      .filter((item) => item.hour >= first && item.hour <= last)
      .map((item) => ({
        key: item.hour,
        label: pad(item.hour),
        value: item.bookings,
        tooltip: `${pad(item.hour)}:00 - ${item.bookings} bookings`,
      }));
  }, [data]);

  const statusRows = data
    ? Object.entries(data.byStatus).map(([status, count]) => ({
        key: status,
        label: <StatusBadge status={status} />,
        value: count,
      }))
    : [];

  const resourceRows = data
    ? data.topResources.map((resource) => ({
        key: resource.resourceId,
        label: resource.name,
        value: resource.bookings,
      }))
    : [];

  return (
    <div>
      <h1>Dashboard</h1>

      <form className="card inline-form" onSubmit={applyInputs}>
        <label>
          From
          <input
            type="date"
            value={inputs.from}
            onChange={(e) => setInputs({ ...inputs, from: e.target.value })}
            required
          />
        </label>
        <label>
          To
          <input
            type="date"
            value={inputs.to}
            onChange={(e) => setInputs({ ...inputs, to: e.target.value })}
            required
          />
        </label>
        <button type="submit">Apply</button>
        <button type="button" className="secondary" onClick={() => applyPreset(7)}>
          Last 7 days
        </button>
        <button type="button" className="secondary" onClick={() => applyPreset(30)}>
          Last 30 days
        </button>
        <button type="button" className="secondary" onClick={() => applyPreset(90)}>
          Last 90 days
        </button>
      </form>

      {error && <p className="error">{error}</p>}
      {loading && !data && <p>Loading...</p>}

      {data && (
        <>
          <div className="stats-grid">
            <div className="stat">
              <div className="stat-value">{data.summary.active}</div>
              <div className="stat-label">Bookings (not cancelled)</div>
            </div>
            <div className="stat">
              <div className="stat-value">{percent(data.summary.noShowRatePercent)}</div>
              <div className="stat-label">
                No-show rate ({data.summary.noShow} of {data.summary.completed + data.summary.noShow})
              </div>
            </div>
            <div className="stat">
              <div className="stat-value">{percent(data.summary.cancellationRatePercent)}</div>
              <div className="stat-label">
                Cancellation rate ({data.summary.cancelled} of {data.summary.total})
              </div>
            </div>
            <div className="stat">
              <div className="stat-value">{data.summary.completed}</div>
              <div className="stat-label">Completed</div>
            </div>
          </div>

          <div className="card">
            <h2>Bookings per day</h2>
            <div className="chart-legend">
              <span>
                <span className="legend-dot main" />
                Bookings
              </span>
              <span>
                <span className="legend-dot extra" />
                Cancelled
              </span>
            </div>
            <BarChart data={dailyData} labelEvery={Math.max(1, Math.ceil(dailyData.length / 10))} />
          </div>

          <div className="two-col">
            <div className="card">
              <h2>By status</h2>
              <HBarList rows={statusRows} />
            </div>
            <div className="card">
              <h2>Busiest resources</h2>
              <HBarList rows={resourceRows} emptyText="No bookings in this period." />
            </div>
          </div>

          <div className="card">
            <h2>Busiest hours</h2>
            {hourData.length === 0 ? (
              <p className="muted">No bookings in this period.</p>
            ) : (
              <BarChart data={hourData} showValues />
            )}
          </div>

          <p className="muted">
            Dates and hours follow your business time zone ({data.timeZone}). The no-show rate counts
            only bookings that are completed or marked as no-show.
          </p>
        </>
      )}
    </div>
  );
}