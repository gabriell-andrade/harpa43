import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import App from './App.tsx'
import type { HinoResponse } from './api/types.ts'
import { hino467, hino7 } from './test/fixtures.ts'

const json = (body: unknown, status: number) =>
  new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } })

let extra: Record<string, HinoResponse> = {}
let fetchSpy: ReturnType<typeof vi.fn>

beforeEach(() => {
  extra = {}
  fetchSpy = vi.fn(async (url: string) => {
    const n = decodeURIComponent(url.replace('/hinos/', ''))
    const hymn = { '7': hino7, '467': hino467, ...extra }[n]
    if (hymn) return json(hymn, 200)
    if (n === '9999') return json({ status: 404, detail: 'Hino 9999 não encontrado.' }, 404)
    return json({ status: 400, detail: 'Número de hino inválido.' }, 400)
  })
  vi.stubGlobal('fetch', fetchSpy)
})

afterEach(() => {
  vi.unstubAllGlobals()
  vi.restoreAllMocks()
})

const input = () => screen.getByLabelText('Número do hino')

async function load(user: ReturnType<typeof userEvent.setup>, n = '7') {
  await user.type(input(), `${n}{Enter}`)
  await screen.findByText(/^\d+ - /)
}

describe('App', () => {
  it('1. 7 + Enter mostra o slide de título e tira o foco do campo', async () => {
    const user = userEvent.setup()
    render(<App />)
    await load(user)
    expect(screen.getByText('7 - Cristo Cura Sim!')).toBeInTheDocument()
    expect(screen.queryByRole('heading')).toBeNull()
    expect(screen.queryByText(/\d\/4/)).toBeNull()
    expect(input()).not.toHaveFocus()
  })

  it('2. Espaço e setas navegam respeitando os limites', async () => {
    const user = userEvent.setup()
    render(<App />)
    await load(user)

    await user.keyboard('{ArrowLeft}')
    expect(screen.getByText('7 - Cristo Cura Sim!')).toBeInTheDocument()

    await user.keyboard(' ')
    expect(screen.getByText('1/4')).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: '7 - Cristo Cura Sim!' })).toBeInTheDocument()
    expect(screen.getByText('Contra os males deste mundo')).toBeInTheDocument()

    await user.keyboard('{ArrowRight}')
    expect(screen.getByText('1/4')).toBeInTheDocument()
    expect(screen.getByText('Seu amor por nós é imenso')).toBeInTheDocument()

    await user.keyboard('{ArrowLeft}')
    expect(screen.getByText('Contra os males deste mundo')).toBeInTheDocument()

    for (let i = 0; i < 10; i++) await user.keyboard(' ')
    expect(screen.getByText('4/4')).toBeInTheDocument()
    expect(screen.getByText('Seu amor por nós é imenso')).toBeInTheDocument()
  })

  it('3. com o foco no campo, Espaço e setas não trocam de slide', async () => {
    const user = userEvent.setup()
    render(<App />)
    await load(user)
    await user.click(input())
    await user.keyboard(' {ArrowRight}')
    expect(input()).toHaveValue('7 ')
    expect(screen.getByText('7 - Cristo Cura Sim!')).toBeInTheDocument()
    expect(screen.queryByText('1/4')).toBeNull()
  })

  it('4. clicar em Buscar também busca e tira o foco do botão', async () => {
    const user = userEvent.setup()
    render(<App />)
    await user.type(input(), '467')
    await user.click(screen.getByRole('button', { name: 'Buscar' }))
    expect(await screen.findByText('467 - Sobre as Ondas do Mar')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Buscar' })).not.toHaveFocus()
  })

  it.each([
    ['9999', 'Hino 9999 não encontrado.'],
    ['abc', 'Número de hino inválido.'],
  ])('5. %s mostra a mensagem da API sem alert e mantém o hino', async (n, detail) => {
    const alertSpy = vi.fn()
    vi.stubGlobal('alert', alertSpy)
    const user = userEvent.setup()
    render(<App />)
    await load(user)
    await user.keyboard(' ')
    await user.clear(input())
    await user.type(input(), `${n}{Enter}`)
    await waitFor(() => expect(screen.getByRole('status')).toHaveTextContent(detail))
    expect(screen.getByText('1/4')).toBeInTheDocument()
    expect(screen.getByText('Contra os males deste mundo')).toBeInTheDocument()
    expect(alertSpy).not.toHaveBeenCalled()
  })

  it('6. campo vazio mostra aviso e não chama a API', async () => {
    const user = userEvent.setup()
    render(<App />)
    await user.click(screen.getByRole('button', { name: 'Buscar' }))
    expect(screen.getByRole('status')).toHaveTextContent('Digite o número do hino.')
    expect(fetchSpy).not.toHaveBeenCalled()
  })

  it('7. HTML na letra aparece como texto literal', async () => {
    extra['1'] = { numero: 1, titulo: 'T', blocos: [{ tipo: 'ESTROFE', linhas: ['<b>x</b>'] }] }
    const user = userEvent.setup()
    const { container } = render(<App />)
    await load(user, '1')
    await user.keyboard(' ')
    expect(screen.getByText('<b>x</b>')).toBeInTheDocument()
    expect(container.querySelector('b')).toBeNull()
  })

  it('8. tela cheia: um único listener e Espaço no botão navega sem alternar', async () => {
    const requestFullscreen = vi.fn().mockResolvedValue(undefined)
    document.documentElement.requestFullscreen = requestFullscreen
    document.exitFullscreen = vi.fn().mockResolvedValue(undefined)
    const addSpy = vi.spyOn(document, 'addEventListener')
    const user = userEvent.setup()
    render(<App />)

    const button = screen.getByRole('button', { name: 'Entrar em tela cheia' })
    await user.click(button)
    await user.click(button)
    await user.click(button)
    expect(addSpy.mock.calls.filter(([type]) => type === 'fullscreenchange')).toHaveLength(1)
    expect(requestFullscreen).toHaveBeenCalledTimes(3)

    await load(user)
    button.focus()
    await user.keyboard(' ')
    expect(screen.getByText('1/4')).toBeInTheDocument()
    expect(requestFullscreen).toHaveBeenCalledTimes(3)
  })
})
