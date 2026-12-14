export const CAR = {
  maker: 'Aero',
  model: 'GT',
  edition: 'Series One',
  tagline: 'Twin-turbo V8 · 3.1 s 0–100 km/h',
  modelUrl: `${import.meta.env.BASE_URL}models/car.glb`,
  dracoPath: `${import.meta.env.BASE_URL}draco/`,
}

export const PAINTS = [
  { id: 'rosso', name: 'Rosso Corsa', hex: '#b3121a' },
  { id: 'pearl', name: 'Pearl White', hex: '#e8e6e0' },
  { id: 'nero', name: 'Nero Daytona', hex: '#0c0c0e' },
  { id: 'blu', name: 'Blu Abu Dhabi', hex: '#1a3f8f' },
  { id: 'giallo', name: 'Giallo Modena', hex: '#e0b20f' },
  { id: 'verde', name: 'Verde British', hex: '#0f4a35' },
  { id: 'argento', name: 'Argento Nürburgring', hex: '#9ba0a6' },
]

// Camera presets, as [position, target]. The car sits at the origin, nose toward -Z.
export const VIEWS = {
  hero: { label: 'Hero', pos: [-5.4, 1.5, -6.0], target: [0, 0.45, 0] },
  front: { label: 'Front', pos: [0, 1.0, -7.6], target: [0, 0.5, 0] },
  side: { label: 'Side', pos: [8.2, 1.0, 0], target: [0, 0.5, 0] },
  rear: { label: 'Rear', pos: [0, 1.1, 7.6], target: [0, 0.5, 0] },
  top: { label: 'Top', pos: [0, 10.5, 0.01], target: [0, 0, 0] },
}
export const INTRO_START = { pos: [-9, 3.6, -12], target: [0, 0.5, 0] }
