import { NavLink } from 'react-router-dom'
import { useAuth } from '../hooks/useAuth'

export default function Navbar() {
  const { user, logout } = useAuth()

  const linkClass = ({ isActive }: { isActive: boolean }) =>
    `flex items-center gap-3 px-4 py-3 text-sm font-medium transition-colors ${
      isActive
        ? 'border-l-[3px] border-accent bg-accent-muted text-text-primary rounded-r-lg'
        : 'text-text-secondary hover:text-text-primary hover:bg-bg-elevated'
    }`

  return (
    <aside className="fixed inset-y-0 left-0 z-30 flex w-64 flex-col bg-bg-primary border-r border-border-subtle">
      {/* Logo area */}
      <div className="flex h-16 items-center gap-3 px-6 border-b border-border-subtle">
        <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-critical-bg text-critical border border-critical-border font-bold text-sm">
          FD
        </div>
        <span className="text-lg text-text-primary font-semibold">Fraud Detection</span>
      </div>

      {/* Navigation links */}
      <nav className="flex-1 space-y-1 px-3 py-4">
        <NavLink to="/dashboard" className={linkClass}>
          <svg className="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
            <path strokeLinecap="round" strokeLinejoin="round" d="M3 12l2-2m0 0l7-7 7 7M5 10v10a1 1 0 001 1h3m10-11l2 2m-2-2v10a1 1 0 01-1 1h-3m-4 0a1 1 0 01-1-1v-4a1 1 0 011-1h2a1 1 0 011 1v4a1 1 0 01-1 1" />
          </svg>
          Dashboard
        </NavLink>
        <NavLink to="/alerts" className={linkClass}>
          <svg className="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
            <path strokeLinecap="round" strokeLinejoin="round" d="M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-2.5L13.732 4.5c-.77-.833-2.694-.833-3.464 0L3.34 16.5c-.77.833.192 2.5 1.732 2.5z" />
          </svg>
          Alerts
        </NavLink>
      </nav>

      {/* User section + logout */}
      <div className="border-t border-border-subtle p-4">
        <div className="flex items-center gap-3 mb-3">
          <div className="flex h-9 w-9 items-center justify-center rounded-full bg-bg-elevated text-sm font-semibold text-text-secondary border border-border-subtle">
            {user?.displayName?.charAt(0).toUpperCase() ?? 'U'}
          </div>
          <div className="flex-1 min-w-0">
            <p className="text-sm font-medium text-text-primary truncate">{user?.displayName ?? 'User'}</p>
            <p className="text-xs text-text-muted truncate">{user?.role ?? ''}</p>
          </div>
        </div>
        <button
          onClick={logout}
          className="flex w-full items-center gap-2 rounded-lg px-4 py-2 text-sm font-medium text-text-muted hover:text-critical hover:bg-critical-bg transition-colors cursor-pointer"
        >
          <svg className="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
            <path strokeLinecap="round" strokeLinejoin="round" d="M17 16l4-4m0 0l-4-4m4 4H7m6 4v1a2 2 0 01-2 2H6a2 2 0 01-2-2V7a2 2 0 012-2h5a2 2 0 012 2v1" />
          </svg>
          Sign out
        </button>
      </div>
      <p className="text-[10px] text-text-muted px-6 pb-3 font-mono">v1.0.0</p>
    </aside>
  )
}
