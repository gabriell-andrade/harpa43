import { ControlBar } from './components/ControlBar.tsx'
import { ProjectionScreen } from './components/ProjectionScreen.tsx'
import { useFullscreen } from './hooks/useFullscreen.ts'
import { useHymnPresentation } from './hooks/useHymnPresentation.ts'
import { useSlideKeyboard } from './hooks/useSlideKeyboard.ts'

export default function App() {
  const { state, search, next, previous } = useHymnPresentation()
  const { isFullscreen, toggle } = useFullscreen()
  useSlideKeyboard({ enabled: state.deck !== null, onNext: next, onPrevious: previous })

  return (
    <>
      <ProjectionScreen deck={state.deck} index={state.index} />
      <ControlBar
        onSearch={search}
        loading={state.loading}
        message={state.message}
        isFullscreen={isFullscreen}
        onToggleFullscreen={toggle}
      />
    </>
  )
}
