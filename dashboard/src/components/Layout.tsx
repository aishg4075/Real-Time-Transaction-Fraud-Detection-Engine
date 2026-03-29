import { Outlet } from 'react-router-dom'
import Navbar from './Navbar'
import { useAuth } from '../hooks/useAuth'

export default function Layout() {
  const { user } = useAuth()

  return (
    <div className="min-h-screen bg-bg-primary">
      <Navbar />
      {/* Top bar */}
      <div className="pl-64">
        <header className="sticky top-0 z-20 flex h-16 items-center justify-end border-b border-border-subtle bg-bg-primary/80 backdrop-blur-md px-8">
          <div className="flex items-center gap-4">
            <div className="flex items-center gap-2">
              <div className="h-2 w-2 rounded-full bg-green-400 animate-pulse" />
              <span className="text-xs text-text-secondary">System Online</span>
            </div>
            <div className="h-4 w-px bg-border-subtle" />
            <span className="text-sm text-text-primary">
              {user?.displayName ?? 'User'}
            </span>
          </div>
        </header>

        {/* Main content */}
        <main className="p-8">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
