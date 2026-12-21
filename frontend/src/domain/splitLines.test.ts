import { describe, expect, it } from 'vitest'
import { MAX_LINES_PER_SLIDE, splitLines } from './splitLines'

function makeLines(count: number): string[] {
  return Array.from({ length: count }, (_, i) => `linha ${i + 1}`)
}

function sizes(parts: string[][]): number[] {
  return parts.map((p) => p.length)
}

describe('splitLines', () => {
  it('usa 8 como limite padrão', () => {
    expect(MAX_LINES_PER_SLIDE).toBe(8)
  })

  it('mantém uma parte quando o bloco é menor que o limite', () => {
    expect(sizes(splitLines(makeLines(5), 8))).toEqual([5])
  })

  it('mantém uma parte quando o bloco é igual ao limite', () => {
    const lines = makeLines(8)
    expect(splitLines(lines, 8)).toEqual([lines])
  })

  it('divide 9 linhas em 5 + 4', () => {
    expect(sizes(splitLines(makeLines(9), 8))).toEqual([5, 4])
  })

  it('divide 16 linhas em 8 + 8', () => {
    expect(sizes(splitLines(makeLines(16), 8))).toEqual([8, 8])
  })

  it('divide 17 linhas em 6 + 6 + 5', () => {
    expect(sizes(splitLines(makeLines(17), 8))).toEqual([6, 6, 5])
  })

  it('aceita bloco de 1 linha', () => {
    expect(splitLines(['linha 1'], 8)).toEqual([['linha 1']])
  })

  it('aceita bloco vazio', () => {
    expect(splitLines([], 8)).toEqual([[]])
  })

  it('respeita limite configurável', () => {
    expect(sizes(splitLines(makeLines(13), 6))).toEqual([5, 4, 4])
    expect(sizes(splitLines(makeLines(11), 10))).toEqual([6, 5])
  })

  it('nunca gera parte com 1 linha nem acima do limite, e preserva a ordem', () => {
    for (let max = 3; max <= 12; max += 1) {
      for (let total = 2; total <= 40; total += 1) {
        const lines = makeLines(total)
        const parts = splitLines(lines, max)
        for (const part of parts) {
          expect(part.length).toBeGreaterThanOrEqual(2)
          expect(part.length).toBeLessThanOrEqual(max)
        }
        expect(parts.flat()).toEqual(lines)
      }
    }
  })

  it('não quebra com entrada congelada e devolve cópia', () => {
    const lines = Object.freeze(makeLines(9))
    const parts = splitLines(lines, 8)
    expect(parts.flat()).toEqual(lines)
    const single = splitLines(Object.freeze(makeLines(3)), 8)
    expect(single[0]).not.toBe(lines)
  })

  it('lança RangeError para limite menor que 3 ou não inteiro', () => {
    expect(() => splitLines(makeLines(5), 2)).toThrow(RangeError)
    expect(() => splitLines(makeLines(5), 0)).toThrow(RangeError)
    expect(() => splitLines(makeLines(5), 8.5)).toThrow(RangeError)
    expect(() => splitLines(makeLines(5), Number.NaN)).toThrow(RangeError)
  })
})
