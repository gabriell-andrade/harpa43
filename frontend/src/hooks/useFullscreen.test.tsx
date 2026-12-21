import { act, renderHook } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { useFullscreen } from './useFullscreen.ts'

afterEach(() => {
  vi.restoreAllMocks()
  Reflect.deleteProperty(document, 'fullscreenElement')
})

describe('useFullscreen', () => {
  it('atualiza o estado no fullscreenchange e remove o listener no unmount', () => {
    const remove = vi.spyOn(document, 'removeEventListener')
    const { result, unmount } = renderHook(() => useFullscreen())
    expect(result.current.isFullscreen).toBe(false)

    Object.defineProperty(document, 'fullscreenElement', { configurable: true, value: document.body })
    act(() => {
      document.dispatchEvent(new Event('fullscreenchange'))
    })
    expect(result.current.isFullscreen).toBe(true)

    unmount()
    expect(remove).toHaveBeenCalledWith('fullscreenchange', expect.any(Function))
  })

  it('toggle não lança se o navegador não tem a API', async () => {
    const { result } = renderHook(() => useFullscreen())
    await act(async () => {
      result.current.toggle()
      await Promise.resolve()
    })
    expect(result.current.isFullscreen).toBe(false)
  })
})
