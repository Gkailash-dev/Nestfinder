import { Suspense, useMemo } from 'react'
import { Canvas } from '@react-three/fiber'
import { ACESFilmicToneMapping, SRGBColorSpace } from 'three'
import Car from './Car.jsx'
import Studio from './Studio.jsx'
import Floor from './Floor.jsx'
import CameraRig from './CameraRig.jsx'

// Pure 3D layer: no UI imports, driven entirely by props.
export default function CarScene({ paint, view, headlights, autoRotate, onUserInteract }) {
  const isMobile = useMemo(() => window.matchMedia('(max-width: 768px), (pointer: coarse)').matches, [])

  const portrait = useMemo(() => window.innerWidth / window.innerHeight < 0.9, [])

  return (
    <Canvas
      className="scene"
      frameloop="demand"
      dpr={[1, isMobile ? 1.5 : 2]}
      shadows
      camera={{ fov: 32, near: 0.1, far: 80, position: [-9, 3.6, -12] }}
      gl={{
        antialias: true,
        powerPreference: 'high-performance',
        toneMapping: ACESFilmicToneMapping,
        toneMappingExposure: 0.95,
        outputColorSpace: SRGBColorSpace,
      }}
    >
      <color attach="background" args={['#07080a']} />
      <fog attach="fog" args={['#07080a', portrait ? 24 : 11, portrait ? 48 : 26]} />
      <Suspense fallback={null}>
        <Studio />
        <Car paint={paint} headlights={headlights} />
        <Floor isMobile={isMobile} />
        <CameraRig view={view} autoRotate={autoRotate} onUserInteract={onUserInteract} />
      </Suspense>
    </Canvas>
  )
}
