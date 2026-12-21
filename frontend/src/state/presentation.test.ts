import { describe, expect, it } from 'vitest'
import { hino467, hino7, hino9999 } from '../test/fixtures.ts'
import {
  initialPresentationState,
  presentationReducer,
  type PresentationState,
} from './presentation.ts'

const loaded = (): PresentationState =>
  presentationReducer(initialPresentationState, { type: 'hymnLoaded', hymn: hino7 })

describe('presentationReducer', () => {
  it('searchStarted liga loading e mantém deck, índice e mensagem', () => {
    const base = { ...presentationReducer(loaded(), { type: 'next' }), message: 'x' }
    const s = presentationReducer(base, { type: 'searchStarted' })
    expect(s).toEqual({ ...base, loading: true })
  })

  it('hymnLoaded troca o deck, zera índice e mensagem', () => {
    const prev = { ...presentationReducer(loaded(), { type: 'next' }), message: 'x', loading: true }
    const s = presentationReducer(prev, { type: 'hymnLoaded', hymn: hino467 })
    expect(s.deck?.header).toBe('467 - Sobre as Ondas do Mar')
    expect(s.index).toBe(0)
    expect(s.message).toBeNull()
    expect(s.loading).toBe(false)
  })

  it('searchFailed mantém o hino e o slide atual', () => {
    const prev = presentationReducer(presentationReducer(loaded(), { type: 'next' }), { type: 'searchStarted' })
    const s = presentationReducer(prev, { type: 'searchFailed', message: 'erro' })
    expect(s.deck).toBe(prev.deck)
    expect(s.index).toBe(1)
    expect(s.message).toBe('erro')
    expect(s.loading).toBe(false)
  })

  it('next e previous andam um slide', () => {
    const s1 = presentationReducer(loaded(), { type: 'next' })
    expect(s1.index).toBe(1)
    expect(presentationReducer(s1, { type: 'previous' }).index).toBe(0)
  })

  it('next no último não passa', () => {
    let s = loaded()
    for (let i = 0; i < 20; i++) s = presentationReducer(s, { type: 'next' })
    expect(s.index).toBe(8)
  })

  it('previous no primeiro não passa', () => {
    expect(presentationReducer(loaded(), { type: 'previous' }).index).toBe(0)
  })

  it('hino longo: next percorre as partes até o fim e previous volta até o título', () => {
    let s = presentationReducer(initialPresentationState, { type: 'hymnLoaded', hymn: hino9999 })
    const total = s.deck?.slides.length ?? 0
    expect(total).toBe(7)
    const seen = [s.index]
    for (let i = 0; i < total + 3; i++) {
      s = presentationReducer(s, { type: 'next' })
      seen.push(s.index)
    }
    expect(seen.slice(0, total)).toEqual([0, 1, 2, 3, 4, 5, 6])
    expect(s.index).toBe(total - 1)
    const back = [s.index]
    for (let i = 0; i < total + 3; i++) {
      s = presentationReducer(s, { type: 'previous' })
      back.push(s.index)
    }
    expect(back.slice(0, total)).toEqual([6, 5, 4, 3, 2, 1, 0])
    expect(s.index).toBe(0)
  })

  it('next e previous sem hino não quebram', () => {
    expect(presentationReducer(initialPresentationState, { type: 'next' })).toEqual(initialPresentationState)
    expect(presentationReducer(initialPresentationState, { type: 'previous' })).toEqual(initialPresentationState)
  })
})
