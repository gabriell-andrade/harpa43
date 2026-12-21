import type { HinoResponse } from '../api/types.ts'
import { buildSlides, nextIndex, previousIndex, type SlideDeck } from '../domain/slides.ts'

export interface PresentationState {
  deck: SlideDeck | null
  index: number
  loading: boolean
  message: string | null
}

export type PresentationAction =
  | { type: 'searchStarted' }
  | { type: 'hymnLoaded'; hymn: HinoResponse }
  | { type: 'searchFailed'; message: string }
  | { type: 'next' }
  | { type: 'previous' }

export const initialPresentationState: PresentationState = {
  deck: null,
  index: 0,
  loading: false,
  message: null,
}

export function presentationReducer(
  state: PresentationState,
  action: PresentationAction,
): PresentationState {
  switch (action.type) {
    case 'searchStarted':
      return { ...state, loading: true }
    case 'hymnLoaded':
      return { deck: buildSlides(action.hymn), index: 0, loading: false, message: null }
    case 'searchFailed':
      return { ...state, loading: false, message: action.message }
    case 'next':
      if (!state.deck) return state
      return { ...state, index: nextIndex(state.index, state.deck.slides.length) }
    case 'previous':
      if (!state.deck) return state
      return { ...state, index: previousIndex(state.index) }
  }
}
