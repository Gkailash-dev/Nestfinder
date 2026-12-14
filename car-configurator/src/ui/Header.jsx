import { CAR } from '../config/car.js'

export default function Header({ paint }) {
  return (
    <header className="header" style={{ '--accent': paint.hex }}>
      <div className="brand">{CAR.maker}</div>
      <h1>
        {CAR.model} <span>{CAR.edition}</span>
      </h1>
      <p>{CAR.tagline}</p>
      <div className="paintname"><i /> {paint.name}</div>
    </header>
  )
}
