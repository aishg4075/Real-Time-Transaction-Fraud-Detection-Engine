import { render, screen } from '@testing-library/react'
import { describe, it, expect } from 'vitest'
import StatsCard from '../components/StatsCard'

describe('StatsCard', () => {
  it('renders value and label', () => {
    render(<StatsCard title="Active Alerts" value={42} />)
    expect(screen.getByText('Active Alerts')).toBeInTheDocument()
    expect(screen.getByText('42')).toBeInTheDocument()
  })

  it('renders formatted numbers', () => {
    render(<StatsCard title="Total Transactions" value="1,234,567" />)
    expect(screen.getByText('Total Transactions')).toBeInTheDocument()
    expect(screen.getByText('1,234,567')).toBeInTheDocument()
  })

  it('renders with accent color', () => {
    render(<StatsCard title="Critical" value={5} accentColor="var(--color-critical)" />)
    expect(screen.getByText('Critical')).toBeInTheDocument()
    expect(screen.getByText('5')).toBeInTheDocument()
  })
})
