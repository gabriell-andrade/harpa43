import { useCallback, useEffect, useReducer, useRef } from 'react'
import { fetchHymn, HymnRequestError } from '../api/hymnApi.ts'
import {
  initialPresentationState,
  presentationReducer,
  type PresentationState,
} from '../state/presentation.ts'

export interface HymnPresentation {
  state: PresentationState
  search: (rawInput: string) => Promise<boolean>
  next: () => void
  previous: () => void
}

export function useHymnPresentation(): HymnPresentation {
  const [state, dispatch] = useReducer(presentationReducer, initialPresentationState)
  const controller = useRef<AbortController | null>(null)

  useEffect(() => () => controller.current?.abort(), [])

  const search = useCallback(async (rawInput: string): Promise<boolean> => {
    const input = rawInput.trim()
    if (input === '') {
      dispatch({ type: 'searchFailed', message: 'Digite o número do hino.' })
      return false
    }

    controller.current?.abort()
    const current = new AbortController()
    controller.current = current
    dispatch({ type: 'searchStarted' })

    try {
      const hymn = await fetchHymn(input, current.signal)
      if (current.signal.aborted) return false
      dispatch({ type: 'hymnLoaded', hymn })
      return true
    } catch (e) {
      if (current.signal.aborted) return false
      const message =
        e instanceof HymnRequestError ? e.message : 'Não foi possível buscar o hino.'
      dispatch({ type: 'searchFailed', message })
      return false
    }
  }, [])

  const next = useCallback(() => dispatch({ type: 'next' }), [])
  const previous = useCallback(() => dispatch({ type: 'previous' }), [])

  return { state, search, next, previous }
}
