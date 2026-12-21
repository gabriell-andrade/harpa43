import { describe, expect, it } from 'vitest'
import type { BlocoResponse, HinoResponse } from '../api/types.ts'
import { hino467, hino7, hino9999 } from '../test/fixtures.ts'
import { buildSlides, counterLabel, nextIndex, partLabel, previousIndex } from './slides.ts'

const E = (t: string): BlocoResponse => ({ tipo: 'ESTROFE', linhas: [t] })
const C = (t: string): BlocoResponse => ({ tipo: 'CORO', linhas: [t] })
const hymn = (blocos: BlocoResponse[]): HinoResponse => ({ numero: 1, titulo: 'T', blocos })
const counters = (h: HinoResponse) => {
  const deck = buildSlides(h)
  return deck.slides.map((_, i) => counterLabel(deck, i))
}

function deepFreeze<T>(o: T): T {
  if (typeof o === 'object' && o !== null) {
    Object.values(o).forEach(deepFreeze)
    Object.freeze(o)
  }
  return o
}

describe('buildSlides', () => {
  it.each([hino7, hino467])('hino %# com coro depois de cada estrofe', (h) => {
    const deck = buildSlides(h)
    expect(deck.slides).toHaveLength(9)
    expect(deck.slides.map((s) => s.kind)).toEqual([
      'title', 'verse', 'chorus', 'verse', 'chorus', 'verse', 'chorus', 'verse', 'chorus',
    ])
    expect(counters(h)).toEqual([null, '1/4', '1/4', '2/4', '2/4', '3/4', '3/4', '4/4', '4/4'])
    h.blocos.forEach((b, i) => {
      const s = deck.slides[i + 1]
      if (s.kind === 'title') throw new Error('inesperado')
      expect(s.lines).toEqual(b.linhas)
    })
  })

  it('sem coro', () => {
    const h = hymn([E('a'), E('b'), E('c')])
    expect(buildSlides(h).slides).toHaveLength(4)
    expect(counters(h)).toEqual([null, '1/3', '2/3', '3/3'])
  })

  it('vários coros diferentes', () => {
    const h = hymn([E('a'), C('A'), E('b'), C('B')])
    const deck = buildSlides(h)
    expect(counters(h)).toEqual([null, '1/2', '1/2', '2/2', '2/2'])
    expect(deck.slides[2]).toMatchObject({ lines: ['A'] })
    expect(deck.slides[4]).toMatchObject({ lines: ['B'] })
  })

  it('coro antes da primeira estrofe', () => {
    expect(counters(hymn([C('c'), E('a'), E('b')]))).toEqual([null, null, '1/2', '2/2'])
  })

  it('hino sem blocos', () => {
    const deck = buildSlides(hymn([]))
    expect(deck.slides).toHaveLength(1)
    expect(deck.totalVerses).toBe(0)
  })

  it('cabeçalho', () => {
    const deck = buildSlides({ numero: 467, titulo: 'X', blocos: [] })
    expect(deck.header).toBe('467 - X')
    expect(deck.slides[0]).toEqual({ kind: 'title', text: '467 - X' })
  })

  it('não altera o hino recebido', () => {
    expect(() => buildSlides(deepFreeze(structuredClone(hino7)))).not.toThrow()
  })
})

const nLines = (prefix: string, n: number) => Array.from({ length: n }, (_, i) => `${prefix} ${i + 1}`)
const labels = (h: HinoResponse, max?: number) => {
  const deck = buildSlides(h, max)
  return deck.slides.map((_, i) => partLabel(deck, i))
}

describe('buildSlides com partes', () => {
  it('hinos curtos não têm part nem indicador', () => {
    for (const h of [hino7, hino467]) {
      const deck = buildSlides(h)
      expect(deck.slides.every((s) => !('part' in s))).toBe(true)
      expect(labels(h).every((l) => l === null)).toBe(true)
    }
  })

  it('estrofe de 17 e coro de 9 viram partes em ordem', () => {
    const deck = buildSlides(hino9999)
    const shape = deck.slides.map((s) => (s.kind === 'title' ? 'title' : `${s.kind}:${s.lines.length}`))
    expect(shape).toEqual(['title', 'verse:6', 'verse:6', 'verse:5', 'chorus:5', 'chorus:4', 'verse:3'])
    const first = deck.slides[1]
    if (first.kind === 'title') throw new Error('inesperado')
    expect(first.lines[0]).toBe('estrofe um linha 1')
    const last = deck.slides[3]
    if (last.kind === 'title') throw new Error('inesperado')
    expect(last.lines[4]).toBe('estrofe um linha 17')
    expect(deck.totalVerses).toBe(2)
  })

  it('contador igual em todas as partes e coro longo não avança', () => {
    expect(counters(hino9999)).toEqual([null, '1/2', '1/2', '1/2', '1/2', '1/2', '2/2'])
    expect(labels(hino9999)).toEqual([null, '1/3', '2/3', '3/3', '1/2', '2/2', null])
  })

  it('hino sem coro com estrofe longa', () => {
    const h = hymn([{ tipo: 'ESTROFE', linhas: nLines('x', 9) }, E('b')])
    expect(counters(h)).toEqual([null, '1/2', '1/2', '2/2'])
    expect(labels(h)).toEqual([null, '1/2', '2/2', null])
  })

  it('dois coros diferentes, um longo', () => {
    const h = hymn([E('a'), C('A'), E('b'), { tipo: 'CORO', linhas: nLines('c', 10) }])
    expect(labels(h)).toEqual([null, null, null, null, '1/2', '2/2'])
    expect(counters(h)).toEqual([null, '1/2', '1/2', '2/2', '2/2', '2/2'])
  })

  it('coro longo antes da primeira estrofe', () => {
    const h = hymn([{ tipo: 'CORO', linhas: nLines('c', 9) }, E('a')])
    expect(counters(h)).toEqual([null, null, null, '1/1'])
    expect(labels(h)).toEqual([null, '1/2', '2/2', null])
  })

  it('aceita o limite como argumento', () => {
    const h = hymn([{ tipo: 'ESTROFE', linhas: nLines('x', 9) }])
    expect(labels(h, 10)).toEqual([null, null])
    expect(labels(h, 6)).toEqual([null, '1/2', '2/2'])
  })
})

describe('limites de navegação', () => {
  it('nextIndex e previousIndex', () => {
    expect(nextIndex(8, 9)).toBe(8)
    expect(nextIndex(0, 9)).toBe(1)
    expect(nextIndex(0, 1)).toBe(0)
    expect(previousIndex(0)).toBe(0)
    expect(previousIndex(3)).toBe(2)
  })
})
