import { describe, expect, it } from 'vitest'
import { fitFontSize } from './fitFontSize.ts'

describe('fitFontSize', () => {
  it('cabe no máximo: devolve max', () => {
    expect(fitFontSize({ max: 15, min: 2, step: 0.2, fits: () => true })).toBe(15)
  })

  it('nunca cabe: devolve min', () => {
    expect(fitFontSize({ max: 15, min: 2, step: 0.2, fits: () => false })).toBe(2)
  })

  it('cabe a partir de 7,3: primeiro valor da sequência menor ou igual', () => {
    expect(fitFontSize({ max: 15, min: 2, step: 0.2, fits: (s) => s <= 7.3 })).toBe(7.2)
  })

  it('passo do título (0,3)', () => {
    expect(fitFontSize({ max: 10, min: 2, step: 0.3, fits: (s) => s <= 5 })).toBe(4.9)
  })

  it('nunca devolve menos que min', () => {
    expect(fitFontSize({ max: 3, min: 2.5, step: 0.4, fits: () => false })).toBe(2.5)
  })

  it('sem acúmulo de erro de ponto flutuante', () => {
    const size = fitFontSize({ max: 15, min: 2, step: 0.2, fits: (s) => s <= 14.6 })
    expect(size).toBe(14.6)
    expect(String(size)).toBe('14.6')
  })
})
