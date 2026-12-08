export default function DashboardMetricCard({ label, value, detail, accent = false }) {
  return (
    <article className={`student-metric-card${accent ? " student-metric-card-accent" : ""}`}>
      <p className="student-metric-label">{label}</p>
      <p className="student-metric-value">{value}</p>
      {detail && <p className="student-metric-detail">{detail}</p>}
    </article>
  );
}
