import type { HinoResponse } from '../api/types.ts'

export type Slide =
  | { kind: 'title'; text: string }
  | { kind: 'verse' | 'chorus'; lines: string[]; verseNumber: number }

export interface SlideDeck {
  header: string
  slides: Slide[]
  totalVerses: number
}

export function buildSlides(hymn: HinoResponse): SlideDeck {
  const header = `${hymn.numero} - ${hymn.titulo}`
  const slides: Slide[] = [{ kind: 'title', text: header }]
  let verseNumber = 0
  for (const bloco of hymn.blocos) {
    if (bloco.tipo === 'ESTROFE') {
      verseNumber += 1
      slides.push({ kind: 'verse', lines: [...bloco.linhas], verseNumber })
    } else {
      slides.push({ kind: 'chorus', lines: [...bloco.linhas], verseNumber })
    }
  }
  return { header, slides, totalVerses: verseNumber }
}

export function counterLabel(deck: SlideDeck, index: number): string | null {
  const slide = deck.slides[index]
  if (!slide || slide.kind === 'title' || slide.verseNumber === 0) return null
  return `${slide.verseNumber}/${deck.totalVerses}`
}

export function nextIndex(index: number, length: number): number {
  return Math.min(index + 1, length - 1)
}

export function previousIndex(index: number): number {
  return Math.max(index - 1, 0)
}
