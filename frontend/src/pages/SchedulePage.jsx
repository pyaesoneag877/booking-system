import { useCallback, useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { api } from "../api/client";

const DAYS = ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"];
const DEFAULT_OPEN = "09:00";
const DEFAULT_CLOSE = "17:00";

function closedDay(day) {
  return { day, open: false, openTime: DEFAULT_OPEN, closeTime: DEFAULT_CLOSE };
}

export default function SchedulePage() {
  const { resourceId } = useParams();
  const [resource, setResource] = useState(null);
  const [week, setWeek] = useState(DAYS.map(closedDay));
  const [periods, setPeriods] = useState([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState("");

  const [hoursError, setHoursError] = useState("");
  const [hoursMessage, setHoursMessage] = useState("");
  const [savingHours, setSavingHours] = useState(false);

  const [blockForm, setBlockForm] = useState({ startDate: "", endDate: "", reason: "" });
  const [blockError, setBlockError] = useState("");
  const [savingBlock, setSavingBlock] = useState(false);

  const load = useCallback(async () => {
    try {
      const [resourceData, hours, blocked] = await Promise.all([
        api(`/api/resources/${resourceId}`),
        api(`/api/resources/${resourceId}/working-hours`),
        api(`/api/resources/${resourceId}/blocked-periods`),
      ]);
      setResource(resourceData);
      setWeek(
        DAYS.map((day) => {
          const found = hours.find((entry) => entry.dayOfWeek === day);
          return found
            ? {
                day,
                open: true,
                openTime: String(found.openTime).slice(0, 5),
                closeTime: String(found.closeTime).slice(0, 5),
              }
            : closedDay(day);
        }),
      );
      setPeriods(blocked);
      setLoadError("");
    } catch (err) {
      setLoadError(err.status === 404 ? "Resource not found." : err.message);
    } finally {
      setLoading(false);
    }
  }, [resourceId]);

  useEffect(() => {
    load();
  }, [load]);

  function updateDay(index, changes) {
    setWeek(week.map((entry, i) => (i === index ? { ...entry, ...changes } : entry)));
    setHoursMessage("");
  }

  function copyMondayToWeekdays() {
    const monday = week[0];
    setWeek(
      week.map((entry, i) =>
        i >= 1 && i <= 4
          ? { ...entry, open: monday.open, openTime: monday.openTime, closeTime: monday.closeTime }
          : entry,
      ),
    );
    setHoursMessage("");
  }

  async function saveHours() {
    setHoursError("");
    setHoursMessage("");
    for (const entry of week) {
      if (entry.open && entry.closeTime <= entry.openTime) {
        setHoursError(`${entry.day}: the closing time must be after the opening time.`);
        return;
      }
    }
    setSavingHours(true);
    try {
      await api(`/api/resources/${resourceId}/working-hours`, {
        method: "PUT",
        body: {
          days: week
            .filter((entry) => entry.open)
            .map((entry) => ({
              dayOfWeek: entry.day,
              openTime: entry.openTime,
              closeTime: entry.closeTime,
            })),
        },
      });
      await load();
      setHoursMessage("Working hours saved.");
    } catch (err) {
      setHoursError(err.message);
    } finally {
      setSavingHours(false);
    }
  }

  function updateBlock(field) {
    return (event) => setBlockForm({ ...blockForm, [field]: event.target.value });
  }

  async function addBlocked(event) {
    event.preventDefault();
    setBlockError("");
    if (blockForm.endDate < blockForm.startDate) {
      setBlockError("The end date must be on or after the start date.");
      return;
    }
    setSavingBlock(true);
    try {
      await api(`/api/resources/${resourceId}/blocked-periods`, {
        method: "POST",
        body: {
          startDate: blockForm.startDate,
          endDate: blockForm.endDate,
          reason: blockForm.reason || null,
        },
      });
      setBlockForm({ startDate: "", endDate: "", reason: "" });
      await load();
    } catch (err) {
      setBlockError(err.message);
    } finally {
      setSavingBlock(false);
    }
  }

  async function removeBlocked(period) {
    if (!window.confirm("Remove this blocked period?")) {
      return;
    }
    try {
      await api(`/api/resources/${resourceId}/blocked-periods/${period.id}`, { method: "DELETE" });
      await load();
    } catch (err) {
      setBlockError(err.message);
    }
  }

  if (loading) {
    return <p>Loading...</p>;
  }
  if (loadError) {
    return (
      <div>
        <p className="error">{loadError}</p>
        <Link to="/resources">Back to resources</Link>
      </div>
    );
  }

  return (
    <div>
      <p>
        <Link to="/resources">&larr; Resources</Link>
      </p>
      <h1>Schedule: {resource.name}</h1>

      <div className="card">
        <h2>Working hours</h2>
        <p className="muted">
          Tick the days this resource is open. If no day is open, there is no schedule: staff can
          book at any time, but customers cannot book it online.
        </p>
        <div className="table-wrap">
          <table className="week">
            <thead>
              <tr>
                <th>Day</th>
                <th>Opens</th>
                <th>Closes</th>
              </tr>
            </thead>
            <tbody>
              {week.map((entry, index) => (
                <tr key={entry.day}>
                  <td>
                    <label className="inline">
                      <input
                        type="checkbox"
                        checked={entry.open}
                        onChange={(e) => updateDay(index, { open: e.target.checked })}
                      />
                      {entry.day.charAt(0) + entry.day.slice(1).toLowerCase()}
                    </label>
                  </td>
                  <td>
                    <input
                      type="time"
                      value={entry.openTime}
                      disabled={!entry.open}
                      onChange={(e) => updateDay(index, { openTime: e.target.value })}
                    />
                  </td>
                  <td>
                    <input
                      type="time"
                      value={entry.closeTime}
                      disabled={!entry.open}
                      onChange={(e) => updateDay(index, { closeTime: e.target.value })}
                    />
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <div className="actions week-tools">
          <button className="secondary" onClick={copyMondayToWeekdays}>
            Copy Monday to Tuesday - Friday
          </button>
          <button onClick={saveHours} disabled={savingHours}>
            {savingHours ? "Saving..." : "Save working hours"}
          </button>
        </div>
        {hoursError && <p className="error">{hoursError}</p>}
        {hoursMessage && <p className="success">{hoursMessage}</p>}
      </div>

      <div className="card">
        <h2>Blocked days</h2>
        <p className="muted">Holidays, maintenance or any day this resource cannot be booked.</p>
        <form className="inline-form" onSubmit={addBlocked}>
          <label>
            From
            <input type="date" value={blockForm.startDate} onChange={updateBlock("startDate")} required />
          </label>
          <label>
            To
            <input type="date" value={blockForm.endDate} onChange={updateBlock("endDate")} required />
          </label>
          <label>
            Reason (optional)
            <input value={blockForm.reason} onChange={updateBlock("reason")} />
          </label>
          <button type="submit" disabled={savingBlock}>
            Add
          </button>
        </form>
        {blockError && <p className="error">{blockError}</p>}

        {periods.length === 0 ? (
          <p className="muted">No blocked days.</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>From</th>
                  <th>To</th>
                  <th>Reason</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {periods.map((period) => (
                  <tr key={period.id}>
                    <td>{period.startDate}</td>
                    <td>{period.endDate}</td>
                    <td>{period.reason ?? ""}</td>
                    <td>
                      <button className="danger" onClick={() => removeBlocked(period)}>
                        Remove
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}