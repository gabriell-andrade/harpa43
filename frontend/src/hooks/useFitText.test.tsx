import { act, render, screen } from '@testing-library/react'
import { useRef } from 'react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { useFitText } from './useFitText.ts'

function Probe({ contentKey }: { contentKey: string }) {
  const ref = useRef<HTMLDivElement>(null)
  useFitText(ref, 'block', contentKey)
  return <div ref={ref} data-testid="box" />
}

// jsdom não mede layout: simula scrollHeight proporcional à fonte e clientHeight fixo.
let factor = 10
beforeEach(() => {
  factor = 10
  vi.useFakeTimers()
  Object.defineProperty(HTMLElement.prototype, 'scrollHeight', {
    configurable: true,
    get(this: HTMLElement) {
      return parseFloat(this.style.fontSize) * factor
    },
  })
  Object.defineProperty(HTMLElement.prototype, 'clientHeight', { configurable: true, get: () => 100 })
})
afterEach(() => {
  vi.useRealTimers()
  Reflect.deleteProperty(HTMLElement.prototype, 'scrollHeight')
  Reflect.deleteProperty(HTMLElement.prototype, 'clientHeight')
})

describe('useFitText', () => {
  it('aplica o maior tamanho que cabe', () => {
    render(<Probe contentKey="a" />)
    expect(screen.getByTestId('box').style.fontSize).toBe('10vw')
  })

  it('recalcula no resize e no fullscreenchange', () => {
    render(<Probe contentKey="a" />)
    const box = screen.getByTestId('box')

    factor = 20
    act(() => {
      window.dispatchEvent(new Event('resize'))
      vi.advanceTimersByTime(50)
    })
    expect(box.style.fontSize).toBe('5vw')

    factor = 50
    act(() => {
      document.dispatchEvent(new Event('fullscreenchange'))
      vi.advanceTimersByTime(50)
    })
    expect(box.style.fontSize).toBe('2vw')
  })

  it('recalcula quando a chave do conteúdo muda', () => {
    const { rerender } = render(<Probe contentKey="a" />)
    factor = 20
    rerender(<Probe contentKey="b" />)
    expect(screen.getByTestId('box').style.fontSize).toBe('5vw')
  })

  it('remove os listeners no unmount', () => {
    const win = vi.spyOn(window, 'removeEventListener')
    const doc = vi.spyOn(document, 'removeEventListener')
    const { unmount } = render(<Probe contentKey="a" />)
    unmount()
    expect(win).toHaveBeenCalledWith('resize', expect.any(Function))
    expect(doc).toHaveBeenCalledWith('fullscreenchange', expect.any(Function))
  })
})
