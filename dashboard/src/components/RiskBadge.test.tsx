import { render, screen } from '@testing-library/react'
import { describe, it, expect } from 'vitest'
import RiskBadge from '../components/RiskBadge'

describe('RiskBadge', () => {
  it('renders CRITICAL with correct text', () => {
    render(<RiskBadge level="CRITICAL" />)
    expect(screen.getByText('CRITICAL')).toBeInTheDocument()
  })

  it('renders HIGH with correct text', () => {
    render(<RiskBadge level="HIGH" />)
    expect(screen.getByText('HIGH')).toBeInTheDocument()
  })

  it('renders MEDIUM with correct text', () => {
    render(<RiskBadge level="MEDIUM" />)
    expect(screen.getByText('MEDIUM')).toBeInTheDocument()
  })

  it('renders LOW with correct text', () => {
    render(<RiskBadge level="LOW" />)
    expect(screen.getByText('LOW')).toBeInTheDocument()
  })

  it('renders pill variant', () => {
    render(<RiskBadge level="CRITICAL" variant="pill" />)
    expect(screen.getByText('CRITICAL')).toBeInTheDocument()
  })
})
