import { useCallback, useState } from 'react'
import CarScene from './scene/CarScene.jsx'
import Header from './ui/Header.jsx'
import Controls from './ui/Controls.jsx'
import Loader from './ui/Loader.jsx'
import { PAINTS } from './config/car.js'

export default function App() {
  const [paint, setPaint] = useState(PAINTS[0])
  const [view, setView] = useState({ id: 'hero', n: 0 }) // n bumps so re-selecting a view re-triggers the move
  const [headlights, setHeadlights] = useState(false)
  const [autoRotate, setAutoRotate] = useState(false)

  const goTo = useCallback((id) => {
    setAutoRotate(false)
    setView((v) => ({ id, n: v.n + 1 }))
  }, [])
  const reset = useCallback(() => {
    setAutoRotate(false)
    setView((v) => ({ id: 'hero', n: v.n + 1 }))
  }, [])

  return (
    <div className="app">
      <CarScene
        paint={paint.hex}
        view={view}
        headlights={headlights}
        autoRotate={autoRotate}
        onUserInteract={() => setView((v) => (v.id ? { ...v, id: null } : v))}
      />
      <Header paint={paint} />
      <Controls
        paint={paint}
        onPaint={setPaint}
        activeView={view.id}
        onView={goTo}
        onReset={reset}
        headlights={headlights}
        onHeadlights={() => setHeadlights((h) => !h)}
        autoRotate={autoRotate}
        onAutoRotate={() => setAutoRotate((a) => !a)}
      />
      <Loader />
    </div>
  )
}
