import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { ControlBar } from './ControlBar.tsx'

const base = { loading: false, message: null, isFullscreen: false, onToggleFullscreen: () => {} }

describe('ControlBar', () => {
  it('Enter no campo envia o texto digitado', async () => {
    const onSearch = vi.fn().mockResolvedValue(false)
    render(<ControlBar {...base} onSearch={onSearch} />)
    await userEvent.type(screen.getByLabelText('Número do hino'), '7{Enter}')
    expect(onSearch).toHaveBeenCalledWith('7')
  })

  it('botão Buscar fica desabilitado enquanto carrega', () => {
    render(<ControlBar {...base} loading onSearch={vi.fn()} />)
    expect(screen.getByRole('button', { name: 'Buscar' })).toBeDisabled()
  })

  it('mostra a mensagem em role=status', () => {
    render(<ControlBar {...base} message="Hino não encontrado." onSearch={vi.fn()} />)
    expect(screen.getByRole('status')).toHaveTextContent('Hino não encontrado.')
  })

  it('o botão de tela cheia tem nome acessível conforme o estado', () => {
    const { rerender } = render(<ControlBar {...base} onSearch={vi.fn()} />)
    expect(screen.getByRole('button', { name: 'Entrar em tela cheia' })).toBeInTheDocument()
    rerender(<ControlBar {...base} isFullscreen onSearch={vi.fn()} />)
    expect(screen.getByRole('button', { name: 'Sair da tela cheia' })).toBeInTheDocument()
  })
})
