export default function StatusBadge({ value }) {
  const safeValue = value || 'UNKNOWN'
  return <span className={`status-badge status-${safeValue.toLowerCase()}`}>{safeValue.replaceAll('_', ' ')}</span>
}
