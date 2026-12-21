import { useEffect } from 'react'
import { isEditableTarget, keyToCommand } from '../lib/keyboard.ts'

interface Options {
  enabled: boolean
  onNext: () => void
  onPrevious: () => void
}

export function useSlideKeyboard({ enabled, onNext, onPrevious }: Options): void {
  useEffect(() => {
    if (!enabled) return

    const handle = (e: KeyboardEvent): 'next' | 'previous' | null => {
      if (isEditableTarget(e.target)) return null
      const command = keyToCommand(e)
      if (command) e.preventDefault()
      return command
    }
    const onKeyDown = (e: KeyboardEvent) => {
      const command = handle(e)
      if (command === 'next') onNext()
      else if (command === 'previous') onPrevious()
    }
    // Espaço num botão focado "clica" no keyup; impede também aqui.
    const onKeyUp = (e: KeyboardEvent) => {
      handle(e)
    }

    document.addEventListener('keydown', onKeyDown)
    document.addEventListener('keyup', onKeyUp)
    return () => {
      document.removeEventListener('keydown', onKeyDown)
      document.removeEventListener('keyup', onKeyUp)
    }
  }, [enabled, onNext, onPrevious])
}
