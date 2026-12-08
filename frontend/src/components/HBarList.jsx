export default function HBarList({ rows, emptyText = "No data for this period." }) {
  if (rows.length === 0) {
    return <p className="muted">{emptyText}</p>;
  }
  const max = Math.max(1, ...rows.map((row) => row.value));

  return (
    <div className="hbar-list">
      {rows.map((row) => (
        <div className="hbar-row" key={row.key}>
          <div className="hbar-label">{row.label}</div>
          <div className="hbar-track">
            <div className="hbar-fill" style={{ width: `${(row.value / max) * 100}%` }} />
          </div>
          <div className="hbar-value">{row.value}</div>
        </div>
      ))}
    </div>
  );
}