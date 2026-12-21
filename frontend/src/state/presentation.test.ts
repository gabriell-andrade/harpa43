import { describe, expect, it } from 'vitest'
import { hino467, hino7 } from '../test/fixtures.ts'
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

  it('next e previous sem hino não quebram', () => {
    expect(presentationReducer(initialPresentationState, { type: 'next' })).toEqual(initialPresentationState)
    expect(presentationReducer(initialPresentationState, { type: 'previous' })).toEqual(initialPresentationState)
  })
})
