import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { buildSlides } from '../domain/slides.ts'
import { hino7 } from '../test/fixtures.ts'
import { ProjectionScreen } from './ProjectionScreen.tsx'

const deck = buildSlides(hino7)

describe('ProjectionScreen', () => {
  it('slide de título: só o título grande, sem título pequeno nem contador', () => {
    render(<ProjectionScreen deck={deck} index={0} />)
    expect(screen.getByText('7 - Cristo Cura Sim!')).toBeInTheDocument()
    expect(screen.queryByRole('heading')).toBeNull()
    expect(screen.queryByText(/\d\/4/)).toBeNull()
  })

  it('slide de estrofe: título pequeno, contador e linhas', () => {
    render(<ProjectionScreen deck={deck} index={3} />)
    expect(screen.getByRole('heading', { name: '7 - Cristo Cura Sim!' })).toBeInTheDocument()
    expect(screen.getByText('2/4')).toBeInTheDocument()
    expect(screen.getByText('Derramou seu sangue puro')).toBeInTheDocument()
  })

  it('sem hino: nada de texto', () => {
    const { container } = render(<ProjectionScreen deck={null} index={0} />)
    expect(container).toHaveTextContent('')
  })
})
