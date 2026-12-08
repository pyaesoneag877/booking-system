export default function BarChart({ data, labelEvery = 1, showValues = false }) {
  const max = Math.max(1, ...data.map((item) => item.value + (item.extra ?? 0)));

  return (
    <div>
      <div className="chart">
        {data.map((item) => (
          <div className="chart-col" key={item.key} title={item.tooltip}>
            {showValues && item.value > 0 && <span className="chart-value">{item.value}</span>}
            {item.extra > 0 && (
              <div
                className="chart-bar extra"
                style={{ height: `${(item.extra / max) * 100}%`, minHeight: 2 }}
              />
            )}
            <div
              className="chart-bar"
              style={{ height: `${(item.value / max) * 100}%`, minHeight: item.value > 0 ? 2 : 0 }}
            />
          </div>
        ))}
      </div>
      <div className="chart-labels">
        {data.map((item, index) => (
          <span className="chart-label" key={item.key}>
            {index % labelEvery === 0 ? item.label : ""}
          </span>
        ))}
      </div>
    </div>
  );
}