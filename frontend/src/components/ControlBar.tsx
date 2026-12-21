import { useState, type FormEvent } from 'react'

interface Props {
  onSearch: (input: string) => Promise<boolean>
  loading: boolean
  message: string | null
  isFullscreen: boolean
  onToggleFullscreen: () => void
}

function blurActive(): void {
  if (document.activeElement instanceof HTMLElement) document.activeElement.blur()
}

export function ControlBar({ onSearch, loading, message, isFullscreen, onToggleFullscreen }: Props) {
  const [value, setValue] = useState('')

  const submit = (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault()
    void onSearch(value).then((ok) => {
      if (ok) blurActive()
    })
  }

  return (
    <div className="bottombar">
      <button
        type="button"
        aria-label={isFullscreen ? 'Sair da tela cheia' : 'Entrar em tela cheia'}
        onClick={(e) => {
          onToggleFullscreen()
          e.currentTarget.blur()
        }}
      >
        ⛶
      </button>

      <div className="message-area">
        <span className="message" role="status" aria-live="polite">
          {message}
        </span>
      </div>

      <form className="search" onSubmit={submit}>
        <input
          type="text"
          inputMode="numeric"
          placeholder="Número do Hino"
          aria-label="Número do hino"
          value={value}
          onChange={(e) => setValue(e.target.value)}
        />
        <button type="submit" disabled={loading}>
          Buscar
        </button>
      </form>
    </div>
  )
}
