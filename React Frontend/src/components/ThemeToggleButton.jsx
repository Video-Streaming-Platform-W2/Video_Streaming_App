import { Moon, Sun } from 'lucide-react'
import { useTheme } from '../context/ThemeContext'

export default function ThemeToggleButton({ className = '' }) {
  const { isDark, toggleTheme } = useTheme()
  const label = isDark ? 'Use bright theme' : 'Use dark theme'
  return <button
    className={`icon-button theme-toggle ${className}`.trim()}
    type="button"
    onClick={toggleTheme}
    title={label}
    aria-label={label}
    aria-pressed={isDark}
  >
    {isDark ? <Sun size={19} /> : <Moon size={19} />}
  </button>
}
