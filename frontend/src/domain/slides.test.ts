import { describe, expect, it } from 'vitest'
import type { BlocoResponse, HinoResponse } from '../api/types.ts'
import { hino467, hino7 } from '../test/fixtures.ts'
import { buildSlides, counterLabel, nextIndex, previousIndex } from './slides.ts'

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

describe('limites de navegação', () => {
  it('nextIndex e previousIndex', () => {
    expect(nextIndex(8, 9)).toBe(8)
    expect(nextIndex(0, 9)).toBe(1)
    expect(nextIndex(0, 1)).toBe(0)
    expect(previousIndex(0)).toBe(0)
    expect(previousIndex(3)).toBe(2)
  })
})
