import { render, screen, fireEvent, waitFor } from '@testing-library/react'
import { describe, it, expect, vi } from 'vitest'
import { BrowserRouter } from 'react-router-dom'
import { AuthProvider } from '../context/AuthContext'
import Login from '../pages/Login'

vi.mock('../api/auth', () => ({
  login: vi.fn(),
}))

vi.mock('../api/client', () => ({
  setTokenProvider: vi.fn(),
  default: {
    post: vi.fn(),
    get: vi.fn(),
    interceptors: {
      request: { use: vi.fn() },
      response: { use: vi.fn() },
    },
  },
}))

function renderLogin() {
  return render(
    <BrowserRouter>
      <AuthProvider>
        <Login />
      </AuthProvider>
    </BrowserRouter>
  )
}

describe('Login', () => {
  it('renders login form with username and password fields', () => {
    renderLogin()
    expect(screen.getByLabelText(/username/i)).toBeInTheDocument()
    expect(screen.getByLabelText(/password/i)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /sign in/i })).toBeInTheDocument()
  })

  it('shows error message on failed login', async () => {
    const { login } = await import('../api/auth')
    const mockedLogin = vi.mocked(login)
    mockedLogin.mockRejectedValueOnce({
      response: { data: { message: 'Invalid credentials' }, status: 401 },
    })

    renderLogin()

    fireEvent.change(screen.getByLabelText(/username/i), {
      target: { value: 'baduser' },
    })
    fireEvent.change(screen.getByLabelText(/password/i), {
      target: { value: 'badpass' },
    })
    fireEvent.click(screen.getByRole('button', { name: /sign in/i }))

    await waitFor(() => {
      expect(screen.getByText('Invalid credentials')).toBeInTheDocument()
    })
  })

  it('submit button exists and is clickable', () => {
    renderLogin()
    const button = screen.getByRole('button', { name: /sign in/i })
    expect(button).toBeInTheDocument()
    expect(button).not.toBeDisabled()
    fireEvent.click(button)
  })
})
