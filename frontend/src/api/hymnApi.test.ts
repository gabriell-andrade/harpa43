import { afterEach, describe, expect, it, vi } from 'vitest'
import { fetchHymn, HymnRequestError } from './hymnApi.ts'
import { hino7 } from '../test/fixtures.ts'

function stubFetch(impl: () => Promise<Response>) {
  const spy = vi.fn<(input: string, init?: RequestInit) => Promise<Response>>(() => impl())
  vi.stubGlobal('fetch', spy)
  return spy
}

const json = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } })

async function failure(p: Promise<unknown>): Promise<HymnRequestError> {
  try {
    await p
  } catch (e) {
    expect(e).toBeInstanceOf(HymnRequestError)
    return e as HymnRequestError
  }
  throw new Error('deveria falhar')
}

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('fetchHymn', () => {
  it('200 válido devolve o hino', async () => {
    const spy = stubFetch(async () => json(hino7))
    await expect(fetchHymn('7')).resolves.toEqual(hino7)
    expect(spy.mock.calls[0][0]).toBe('/hinos/7')
  })

  it.each([404, 400])('%i com detail mostra o detail', async (status) => {
    stubFetch(async () => json({ title: 'x', status, detail: 'Hino não encontrado.' }, status))
    const e = await failure(fetchHymn('9999'))
    expect(e.message).toBe('Hino não encontrado.')
    expect(e.status).toBe(status)
  })

  it('erro sem JSON mostra mensagem com o status', async () => {
    stubFetch(async () => new Response('Bad Gateway', { status: 502 }))
    const e = await failure(fetchHymn('7'))
    expect(e.message).toBe('Não foi possível buscar o hino (erro 502).')
    expect(e.status).toBe(502)
  })

  it('erro com JSON sem detail usa a mensagem com status', async () => {
    stubFetch(async () => json({ title: 'x' }, 500))
    expect((await failure(fetchHymn('7'))).message).toBe('Não foi possível buscar o hino (erro 500).')
  })

  it('falha de rede', async () => {
    stubFetch(async () => {
      throw new TypeError('Failed to fetch')
    })
    expect((await failure(fetchHymn('7'))).message).toBe('Não foi possível falar com o servidor.')
  })

  it.each([
    ['sem titulo', { numero: 7, blocos: [] }],
    ['sem numero', { titulo: 'x', blocos: [] }],
    ['blocos não é array', { numero: 7, titulo: 'x', blocos: 'a' }],
    ['corpo não é objeto', 'texto'],
  ])('corpo inválido (%s)', async (_nome, body) => {
    stubFetch(async () => json(body))
    expect((await failure(fetchHymn('7'))).message).toBe('Resposta inesperada do servidor.')
  })

  it('aplica encodeURIComponent', async () => {
    const spy = stubFetch(async () => json(hino7))
    await fetchHymn('7/1')
    expect(spy.mock.calls[0][0]).toBe('/hinos/7%2F1')
  })

  it('propaga AbortError', async () => {
    stubFetch(async () => {
      throw new DOMException('aborted', 'AbortError')
    })
    await expect(fetchHymn('7')).rejects.toMatchObject({ name: 'AbortError' })
  })
})
