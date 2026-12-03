import { useEffect, useState } from "react";

const DURATIONS = [30, 60, 90, 120];

function todayString() {
  return new Date().toLocaleDateString("en-CA"); // yyyy-mm-dd
}

export default function SlotPicker({ fetchAvailability, selectedSlot, onSelect, refreshKey = 0 }) {
  const [date, setDate] = useState(todayString());
  const [duration, setDuration] = useState(60);
  const [slots, setSlots] = useState([]);
  const [timeZone, setTimeZone] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    onSelect(null);
    if (!date) {
      return undefined;
    }

    let cancelled = false; // ignore answers that arrive after the user changed the search
    setLoading(true);
    fetchAvailability(date, duration)
      .then((result) => {
        if (cancelled) {
          return;
        }
        setSlots(result.slots);
        setTimeZone(result.timeZone);
        setError("");
      })
      .catch((err) => {
        if (cancelled) {
          return;
        }
        setSlots([]);
        setError(err.message);
      })
      .finally(() => {
        if (!cancelled) {
          setLoading(false);
        }
      });

    return () => {
      cancelled = true;
    };
  }, [fetchAvailability, date, duration, refreshKey, onSelect]);

  return (
    <div>
      <div className="row">
        <label>
          Date
          <input
            type="date"
            value={date}
            min={todayString()}
            onChange={(e) => setDate(e.target.value)}
          />
        </label>
        <label>
          Duration
          <select value={duration} onChange={(e) => setDuration(Number(e.target.value))}>
            {DURATIONS.map((minutes) => (
              <option key={minutes} value={minutes}>
                {minutes} minutes
              </option>
            ))}
          </select>
        </label>
      </div>

      {error && <p className="error">{error}</p>}

      {loading ? (
        <p className="muted">Loading times...</p>
      ) : slots.length === 0 && !error ? (
        <p className="muted">No free times on this date.</p>
      ) : (
        <div className="slots">
          {slots.map((slot) => {
            const selected = selectedSlot?.startTime === slot.startTime;
            return (
              <button
                type="button"
                key={slot.startTime}
                className={`secondary slot${selected ? " selected" : ""}`}
                onClick={() => onSelect(slot)}
              >
                {slot.localStartTime.slice(0, 5)} - {slot.localEndTime.slice(0, 5)}
              </button>
            );
          })}
        </div>
      )}

      {timeZone && <p className="muted">Times are shown in {timeZone}.</p>}
    </div>
  );
}