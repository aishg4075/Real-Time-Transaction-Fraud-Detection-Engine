import { renderHook, act } from '@testing-library/react'
import { describe, it, expect } from 'vitest'
import type { ReactNode } from 'react'
import { AuthProvider } from '../context/AuthContext'
import { useAuth } from '../hooks/useAuth'

function wrapper({ children }: { children: ReactNode }) {
  return <AuthProvider>{children}</AuthProvider>
}

describe('useAuth', () => {
  it('returns isAuthenticated false when no token', () => {
    const { result } = renderHook(() => useAuth(), { wrapper })
    expect(result.current.isAuthenticated).toBe(false)
    expect(result.current.user).toBeNull()
    expect(result.current.token).toBeNull()
  })

  it('returns isAuthenticated true after login', () => {
    const { result } = renderHook(() => useAuth(), { wrapper })

    act(() => {
      result.current.login('test-token-123', {
        username: 'analyst1',
        role: 'ANALYST',
        displayName: 'Test Analyst',
      })
    })

    expect(result.current.isAuthenticated).toBe(true)
    expect(result.current.token).toBe('test-token-123')
    expect(result.current.user).toEqual({
      username: 'analyst1',
      role: 'ANALYST',
      displayName: 'Test Analyst',
    })
  })
})
