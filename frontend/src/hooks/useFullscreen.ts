import { useCallback, useEffect, useState } from 'react'

export function useFullscreen(): { isFullscreen: boolean; toggle: () => void } {
  const [isFullscreen, setIsFullscreen] = useState(() => Boolean(document.fullscreenElement))

  useEffect(() => {
    const onChange = () => setIsFullscreen(Boolean(document.fullscreenElement))
    document.addEventListener('fullscreenchange', onChange)
    return () => document.removeEventListener('fullscreenchange', onChange)
  }, [])

  const toggle = useCallback(() => {
    const action = document.fullscreenElement
      ? () => document.exitFullscreen()
      : () => document.documentElement.requestFullscreen()
    // o navegador pode recusar (ou não ter a API): nada a fazer
    Promise.resolve()
      .then(action)
      .catch(() => {})
  }, [])

  return { isFullscreen, toggle }
}
