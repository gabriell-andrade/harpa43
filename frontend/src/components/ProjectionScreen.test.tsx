import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { buildSlides } from '../domain/slides.ts'
import { hino7, hino9999 } from '../test/fixtures.ts'
import { ProjectionScreen } from './ProjectionScreen.tsx'

const deck = buildSlides(hino7)
const longDeck = buildSlides(hino9999)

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

  it('slide de parte: contador e indicador de parte', () => {
    render(<ProjectionScreen deck={longDeck} index={2} />)
    expect(screen.getByLabelText('Parte 2 de 3')).toHaveTextContent('2/3')
    expect(screen.getByText('1/2')).toBeInTheDocument()
  })

  it('bloco não dividido: sem indicador de parte', () => {
    render(<ProjectionScreen deck={longDeck} index={6} />)
    expect(screen.queryByLabelText(/^Parte /)).toBeNull()
    expect(screen.getByText('2/2')).toBeInTheDocument()
  })

  it('título de hino longo: sem contador nem indicador', () => {
    render(<ProjectionScreen deck={longDeck} index={0} />)
    expect(screen.queryByLabelText(/^Parte /)).toBeNull()
    expect(screen.queryByText(/^\d\/\d$/)).toBeNull()
  })

  it('coro longo antes da primeira estrofe: só o indicador', () => {
    const chorusFirst = buildSlides({
      numero: 9998,
      titulo: 'Coro Primeiro',
      blocos: [
        { tipo: 'CORO', linhas: Array.from({ length: 9 }, (_, i) => `coro linha ${i + 1}`) },
        { tipo: 'ESTROFE', linhas: ['estrofe linha 1'] },
      ],
    })
    render(<ProjectionScreen deck={chorusFirst} index={1} />)
    expect(screen.getByLabelText('Parte 1 de 2')).toBeInTheDocument()
    expect(screen.queryByText('1/1')).toBeNull()
  })

  it('sem hino: nada de texto', () => {
    const { container } = render(<ProjectionScreen deck={null} index={0} />)
    expect(container).toHaveTextContent('')
  })
})
