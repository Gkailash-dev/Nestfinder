import { useEffect, useLayoutEffect, useMemo, useRef } from 'react'
import { useFrame, useThree } from '@react-three/fiber'
import { useGLTF } from '@react-three/drei'
import { Color, MathUtils, MeshPhysicalMaterial } from 'three'
import { CAR } from '../config/car.js'

useGLTF.setDecoderPath(CAR.dracoPath)
useGLTF.preload(CAR.modelUrl)

const HEADLIGHT_GLOW = 6
const TAILLIGHT_GLOW = 2.2

export default function Car({ paint, headlights }) {
  const { scene } = useGLTF(CAR.modelUrl)
  const invalidate = useThree((s) => s.invalidate)
  const mats = useRef({})
  const target = useMemo(() => new Color(paint), [paint])
  const spots = useRef([])
  const glow = useRef(0)

  // One-time material tuning: clear-coated metallic paint, tinted glass, glowing lamps.
  useLayoutEffect(() => {
    const m = {}
    scene.traverse((o) => {
      if (!o.isMesh) return
      o.castShadow = true
      o.receiveShadow = true
      const mat = o.material
      if (!mat) return
      switch (mat.name) {
        case 'Body_Color': {
          const paintMat = new MeshPhysicalMaterial({
            color: new Color(paint),
            metalness: 0.85,
            roughness: 0.28,
            clearcoat: 1,
            clearcoatRoughness: 0.03,
            envMapIntensity: 1.4,
          })
          o.material = paintMat
          m.paint = paintMat
          break
        }
        case 'Glass_Gray':
          mat.transparent = true
          mat.opacity = 0.42
          mat.roughness = 0.02
          mat.metalness = 0.1
          mat.envMapIntensity = 1.6
          mat.depthWrite = false
          o.castShadow = false
          break
        case 'Projector_Glass':
          m.head = mat
          mat.emissive = new Color('#fff4e0')
          mat.emissiveIntensity = 0
          break
        case 'Taillight_Glass':
          m.tail = mat
          mat.emissive = new Color('#ff1010')
          mat.emissiveIntensity = 0.15
          break
        case 'Turn_Signal_LED':
          m.led = mat
          mat.emissive = new Color('#ffd9a0')
          mat.emissiveIntensity = 0
          break
        case 'metal_gray':
        case 'metal_chrome':
          mat.envMapIntensity = mat.name === 'metal_gray' ? 0.8 : 1.5
          break
        default:
          mat.envMapIntensity = 1
      }
    })
    mats.current = m
    invalidate()
  }, [scene]) // eslint-disable-line react-hooks/exhaustive-deps

  useEffect(() => invalidate(), [paint, headlights, invalidate])

  // Smooth paint and lamp transitions; keeps rendering only while values are still moving.
  useFrame((_, dt) => {
    const k = 1 - Math.exp(-dt * 7)
    let moving = false
    const p = mats.current.paint
    if (p) {
      p.color.lerp(target, k)
      if (Math.abs(p.color.r - target.r) + Math.abs(p.color.g - target.g) + Math.abs(p.color.b - target.b) > 0.004) moving = true
      else p.color.copy(target)
    }
    const goal = headlights ? 1 : 0
    glow.current = MathUtils.lerp(glow.current, goal, k)
    if (Math.abs(glow.current - goal) > 0.003) moving = true
    else glow.current = goal
    const g = glow.current
    const { head, tail, led } = mats.current
    if (head) head.emissiveIntensity = g * HEADLIGHT_GLOW
    if (led) led.emissiveIntensity = g * 3
    if (tail) tail.emissiveIntensity = 0.15 + g * TAILLIGHT_GLOW
    spots.current.forEach((s) => s && (s.intensity = g * 90))
    if (moving) invalidate()
  })

  return (
    <group>
      <primitive object={scene} />
      {/* Real beams: two spots thrown from the headlamps along -Z (nose direction) */}
      {[-0.62, 0.62].map((x, i) => (
        <group key={x} position={[x, 0.62, -1.9]}>
          <spotLight
            ref={(el) => (spots.current[i] = el)}
            intensity={0}
            angle={0.42}
            penumbra={0.8}
            distance={14}
            decay={1.6}
            color="#fff1d6"
          />
          <object3D position={[x * 0.3, -0.35, -9]} ref={(t) => t && spots.current[i] && (spots.current[i].target = t)} />
        </group>
      ))}
    </group>
  )
}
