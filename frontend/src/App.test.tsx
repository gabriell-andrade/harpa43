import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import App from './App.tsx'

describe('App', () => {
  it('renderiza a área principal', () => {
    render(<App />)
    expect(screen.getByRole('main', { name: 'Harpa 43' })).toBeInTheDocument()
  })
})
