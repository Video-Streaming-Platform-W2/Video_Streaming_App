export default function Loading({ label = 'Loading' }) {
  return (
    <div className="state-panel" role="status">
      <span className="spinner-wrap" aria-hidden="true"><span className="spinner" /></span>
      <p>{label}</p>
    </div>
  )
}
