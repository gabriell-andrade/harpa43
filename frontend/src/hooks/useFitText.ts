import { useLayoutEffect, type RefObject } from 'react'
import { fitFontSize } from '../lib/fitFontSize.ts'

export type FitMode = 'block' | 'title'

function fit(el: HTMLElement, mode: FitMode): void {
  const options =
    mode === 'block'
      ? { max: 15, min: 2, step: 0.2, fits: () => el.scrollHeight <= el.clientHeight }
      : { max: 10, min: 2, step: 0.3, fits: () => el.scrollWidth <= el.clientWidth }
  const size = fitFontSize({
    ...options,
    fits: (s) => {
      el.style.fontSize = `${s}vw`
      return options.fits()
    },
  })
  el.style.fontSize = `${size}vw`
}

/** Ajusta o tamanho da fonte do elemento (imperativo, sem setState). */
export function useFitText(ref: RefObject<HTMLElement | null>, mode: FitMode, contentKey: string): void {
  useLayoutEffect(() => {
    const el = ref.current
    if (!el) return
    fit(el, mode)

    let frame = 0
    const schedule = () => {
      cancelAnimationFrame(frame)
      frame = requestAnimationFrame(() => fit(el, mode))
    }
    window.addEventListener('resize', schedule)
    document.addEventListener('fullscreenchange', schedule)
    return () => {
      cancelAnimationFrame(frame)
      window.removeEventListener('resize', schedule)
      document.removeEventListener('fullscreenchange', schedule)
    }
  }, [ref, mode, contentKey])
}
