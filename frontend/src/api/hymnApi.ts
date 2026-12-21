import type { HinoResponse, ProblemDetail } from './types.ts'

export class HymnRequestError extends Error {
  status?: number

  constructor(message: string, status?: number) {
    super(message)
    this.name = 'HymnRequestError'
    this.status = status
  }
}

function isHymn(value: unknown): value is HinoResponse {
  if (typeof value !== 'object' || value === null) return false
  const v = value as Record<string, unknown>
  return (
    typeof v.numero === 'number' &&
    typeof v.titulo === 'string' &&
    Array.isArray(v.blocos)
  )
}

async function readJson(res: Response): Promise<unknown> {
  try {
    return await res.json()
  } catch {
    return null
  }
}

export async function fetchHymn(input: string, signal?: AbortSignal): Promise<HinoResponse> {
  let res: Response
  try {
    res = await fetch('/hinos/' + encodeURIComponent(input), { signal })
  } catch (e) {
    if (e instanceof DOMException && e.name === 'AbortError') throw e
    throw new HymnRequestError('Não foi possível falar com o servidor.')
  }

  const body = await readJson(res)

  if (!res.ok) {
    const detail = (body as ProblemDetail | null)?.detail
    if (typeof detail === 'string' && detail.length > 0) {
      throw new HymnRequestError(detail, res.status)
    }
    throw new HymnRequestError(`Não foi possível buscar o hino (erro ${res.status}).`, res.status)
  }

  if (!isHymn(body)) {
    throw new HymnRequestError('Resposta inesperada do servidor.', res.status)
  }
  return body
}
