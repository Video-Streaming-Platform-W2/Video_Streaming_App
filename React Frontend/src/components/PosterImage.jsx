import { useEffect, useState } from 'react'
import api from '../services/api'

export function useMediaSource(source) {
  const [resolved, setResolved] = useState(() => typeof source === 'string' && (/^https?:\/\//i.test(source) || source.startsWith('blob:')) ? source : '')
  useEffect(() => {
    let active = true; let objectUrl = ''
    if (!source) { setResolved(''); return () => { active = false } }
    if (/^https?:\/\//i.test(source) || source.startsWith('blob:')) { setResolved(source); return () => { active = false } }
    api.get(source, { responseType: 'blob' }).then((response) => { if (!active) return; objectUrl = URL.createObjectURL(response.data); setResolved(objectUrl) }).catch(() => { if (active) setResolved('') })
    return () => { active = false; if (objectUrl) URL.revokeObjectURL(objectUrl) }
  }, [source])
  return resolved
}

export default function PosterImage({ source, alt, className = '' }) {
  const resolved = useMediaSource(source)
  if (!resolved) return <div className={`poster-fallback ${className}`} role="img" aria-label={alt}><span>{alt?.slice(0, 1) || 'F'}</span></div>
  return <img className={className} src={resolved} alt={alt} loading="lazy" onError={(event) => { event.currentTarget.onerror = null; event.currentTarget.src = '/cinema-backdrop.png' }} />
}
