import { PAINTS, VIEWS } from '../config/car.js'

const VIEW_IDS = ['front', 'side', 'rear', 'top']

function Toggle({ label, on, onClick, icon }) {
  return (
    <button className={`toggle ${on ? 'on' : ''}`} onClick={onClick} aria-pressed={on}>
      <span className="ico">{icon}</span>
      <span>{label}</span>
      <span className="sw"><b /></span>
    </button>
  )
}

export default function Controls({ paint, onPaint, activeView, onView, onReset, headlights, onHeadlights, autoRotate, onAutoRotate }) {
  return (
    <aside className="panel" style={{ '--accent': paint.hex }}>
      <section>
        <h2>Paint</h2>
        <div className="swatches" role="radiogroup" aria-label="Paint colour">
          {PAINTS.map((p) => (
            <button
              key={p.id}
              role="radio"
              aria-checked={p.id === paint.id}
              aria-label={p.name}
              title={p.name}
              className={`swatch ${p.id === paint.id ? 'active' : ''}`}
              style={{ '--c': p.hex }}
              onClick={() => onPaint(p)}
            />
          ))}
        </div>
      </section>

      <section>
        <h2>View</h2>
        <div className="seg">
          {VIEW_IDS.map((id) => (
            <button key={id} className={activeView === id ? 'active' : ''} onClick={() => onView(id)}>
              {VIEWS[id].label}
            </button>
          ))}
        </div>
      </section>

      <section className="toggles">
        <Toggle label="Headlights" on={headlights} onClick={onHeadlights} icon="✦" />
        <Toggle label="360° Rotate" on={autoRotate} onClick={onAutoRotate} icon="⟳" />
      </section>

      <button className="reset" onClick={onReset}>Reset view</button>
      <p className="hint">Drag to orbit · scroll / pinch to zoom</p>
    </aside>
  )
}
