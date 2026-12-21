import { act, renderHook, waitFor } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { hino467, hino7 } from '../test/fixtures.ts'
import { useHymnPresentation } from './useHymnPresentation.ts'

afterEach(() => {
  vi.unstubAllGlobals()
})

const json = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } })

describe('useHymnPresentation', () => {
  it('campo vazio não chama a API', async () => {
    const fetchSpy = vi.fn()
    vi.stubGlobal('fetch', fetchSpy)
    const { result } = renderHook(() => useHymnPresentation())
    let ok = true
    await act(async () => {
      ok = await result.current.search('   ')
    })
    expect(ok).toBe(false)
    expect(fetchSpy).not.toHaveBeenCalled()
    expect(result.current.state.message).toBe('Digite o número do hino.')
  })

  it('duas buscas rápidas: vale a última', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn((url: string, init?: RequestInit) => {
        if (url.endsWith('/7')) {
          return new Promise<Response>((_resolve, reject) => {
            init?.signal?.addEventListener('abort', () => reject(new DOMException('a', 'AbortError')))
          })
        }
        return Promise.resolve(json(hino467))
      }),
    )
    const { result } = renderHook(() => useHymnPresentation())
    let first: Promise<boolean> = Promise.resolve(false)
    act(() => {
      first = result.current.search('7')
    })
    await act(async () => {
      await result.current.search('467')
    })
    await expect(first).resolves.toBe(false)
    await waitFor(() => expect(result.current.state.deck?.header).toBe('467 - Sobre as Ondas do Mar'))
    expect(result.current.state.loading).toBe(false)
  })

  it('sucesso devolve true e carrega o hino', async () => {
    vi.stubGlobal('fetch', vi.fn(() => Promise.resolve(json(hino7))))
    const { result } = renderHook(() => useHymnPresentation())
    let ok = false
    await act(async () => {
      ok = await result.current.search(' 7 ')
    })
    expect(ok).toBe(true)
    expect(result.current.state.deck?.header).toBe('7 - Cristo Cura Sim!')
  })
})
