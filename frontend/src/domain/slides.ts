import type { HinoResponse } from '../api/types.ts'
import { MAX_LINES_PER_SLIDE, splitLines } from './splitLines.ts'

export interface SlidePart {
  number: number
  total: number
}

export type Slide =
  | { kind: 'title'; text: string }
  | { kind: 'verse' | 'chorus'; lines: string[]; verseNumber: number; part?: SlidePart }

export interface SlideDeck {
  header: string
  slides: Slide[]
  totalVerses: number
}

export function buildSlides(hymn: HinoResponse, maxLines: number = MAX_LINES_PER_SLIDE): SlideDeck {
  const header = `${hymn.numero} - ${hymn.titulo}`
  const slides: Slide[] = [{ kind: 'title', text: header }]
  let verseNumber = 0
  for (const bloco of hymn.blocos) {
    const kind = bloco.tipo === 'ESTROFE' ? 'verse' : 'chorus'
    if (kind === 'verse') verseNumber += 1
    const parts = splitLines(bloco.linhas, maxLines)
    parts.forEach((lines, i) => {
      slides.push(
        parts.length > 1
          ? { kind, lines, verseNumber, part: { number: i + 1, total: parts.length } }
          : { kind, lines, verseNumber },
      )
    })
  }
  return { header, slides, totalVerses: verseNumber }
}

export function partLabel(deck: SlideDeck, index: number): string | null {
  const slide = deck.slides[index]
  if (!slide || slide.kind === 'title' || !slide.part) return null
  return `${slide.part.number}/${slide.part.total}`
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
