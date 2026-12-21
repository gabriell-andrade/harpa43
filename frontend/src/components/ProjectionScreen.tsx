import { useRef } from 'react'
import { useFitText } from '../hooks/useFitText.ts'
import { counterLabel, type SlideDeck } from '../domain/slides.ts'

interface Props {
  deck: SlideDeck | null
  index: number
}

export function ProjectionScreen({ deck, index }: Props) {
  const verseRef = useRef<HTMLDivElement>(null)
  const slide = deck?.slides[index]
  const isTitle = slide?.kind === 'title'
  useFitText(verseRef, isTitle ? 'title' : 'block', deck ? `${deck.header}|${index}` : '')

  if (!deck || !slide) return <div className="app" />

  const counter = counterLabel(deck, index)
  const part = slide.kind === 'title' ? undefined : slide.part
  const lines = slide.kind === 'title' ? [slide.text] : slide.lines

  return (
    <div className="app">
      {!isTitle && <h1 className="small-title">{deck.header}</h1>}
      {(counter || part) && (
        <div className="counter">
          {part && (
            <span className="part-indicator" aria-label={`Parte ${part.number} de ${part.total}`}>
              {part.number}/{part.total}
            </span>
          )}
          {counter && <span>{counter}</span>}
        </div>
      )}
      <div className="verse" ref={verseRef}>
        {lines.map((line, i) => (
          <div key={i} className={isTitle ? 'line big-title' : 'line'}>
            {line}
          </div>
        ))}
      </div>
    </div>
  )
}
