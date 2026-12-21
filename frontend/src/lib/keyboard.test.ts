import { describe, expect, it } from 'vitest'
import { isEditableTarget, keyToCommand } from './keyboard.ts'

describe('isEditableTarget', () => {
  it.each(['input', 'textarea', 'select'])('%s é editável', (tag) => {
    expect(isEditableTarget(document.createElement(tag))).toBe(true)
  })

  it('contentEditable é editável', () => {
    const div = document.createElement('div')
    // jsdom não implementa isContentEditable; simula como o navegador
    Object.defineProperty(div, 'isContentEditable', { value: true })
    expect(isEditableTarget(div)).toBe(true)
  })

  it('button, body e null não são editáveis', () => {
    expect(isEditableTarget(document.createElement('button'))).toBe(false)
    expect(isEditableTarget(document.body)).toBe(false)
    expect(isEditableTarget(null)).toBe(false)
  })
})

describe('keyToCommand', () => {
  const k = (key: string, mods: Partial<{ ctrlKey: boolean; altKey: boolean; metaKey: boolean }> = {}) =>
    keyToCommand({ key, ctrlKey: false, altKey: false, metaKey: false, ...mods })

  it('mapeia as teclas', () => {
    expect(k(' ')).toBe('next')
    expect(k('Spacebar')).toBe('next')
    expect(k('ArrowRight')).toBe('next')
    expect(k('ArrowLeft')).toBe('previous')
    expect(k('a')).toBeNull()
  })

  it('ignora com modificadores', () => {
    expect(k('ArrowLeft', { altKey: true })).toBeNull()
    expect(k('ArrowRight', { ctrlKey: true })).toBeNull()
    expect(k(' ', { metaKey: true })).toBeNull()
  })
})
