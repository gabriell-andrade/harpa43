export type SlideCommand = 'next' | 'previous'

export function isEditableTarget(target: EventTarget | null): boolean {
  if (!(target instanceof HTMLElement)) return false
  const tag = target.tagName
  return tag === 'INPUT' || tag === 'TEXTAREA' || tag === 'SELECT' || target.isContentEditable === true
}

export function keyToCommand(e: {
  key: string
  ctrlKey: boolean
  altKey: boolean
  metaKey: boolean
}): SlideCommand | null {
  if (e.ctrlKey || e.altKey || e.metaKey) return null
  switch (e.key) {
    case ' ':
    case 'Spacebar':
    case 'ArrowRight':
      return 'next'
    case 'ArrowLeft':
      return 'previous'
    default:
      return null
  }
}
