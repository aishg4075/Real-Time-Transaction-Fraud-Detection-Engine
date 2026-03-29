import { render, screen } from '@testing-library/react'
import { describe, it, expect, vi } from 'vitest'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { AuthContext } from '../context/authContextValue'
import type { AuthContextType } from '../context/authContextValue'
import ProtectedRoute from '../components/ProtectedRoute'

function renderWithAuth(
  initialPath: string,
  authOverrides: Partial<AuthContextType> = {}
) {
  const defaultAuth: AuthContextType = {
    user: null,
    token: null,
    login: vi.fn(),
    logout: vi.fn(),
    isAuthenticated: false,
    isAdmin: false,
    ...authOverrides,
  }

  return render(
    <AuthContext.Provider value={defaultAuth}>
      <MemoryRouter initialEntries={[initialPath]}>
        <Routes>
          <Route
            path="/dashboard"
            element={
              <ProtectedRoute>
                <div>Protected Content</div>
              </ProtectedRoute>
            }
          />
          <Route path="/login" element={<div>Login Page</div>} />
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>
  )
}

describe('ProtectedRoute', () => {
  it('renders children when user is authenticated', () => {
    renderWithAuth('/dashboard', {
      isAuthenticated: true,
      token: 'fake-jwt-token',
      user: { username: 'analyst1', role: 'ANALYST', displayName: 'Test Analyst' },
    })

    expect(screen.getByText('Protected Content')).toBeInTheDocument()
    expect(screen.queryByText('Login Page')).not.toBeInTheDocument()
  })

  it('redirects to /login when not authenticated', () => {
    renderWithAuth('/dashboard', {
      isAuthenticated: false,
    })

    expect(screen.queryByText('Protected Content')).not.toBeInTheDocument()
    expect(screen.getByText('Login Page')).toBeInTheDocument()
  })
})
