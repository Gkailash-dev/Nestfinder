import { useEffect, useRef } from 'react'
import { useFrame, useThree } from '@react-three/fiber'
import { OrbitControls } from '@react-three/drei'
import { Vector3 } from 'three'
import { VIEWS, INTRO_START } from '../config/car.js'

const v = (a) => new Vector3(...a)
// Pull the camera back on narrow (portrait) screens so the whole car stays in frame.
const fitScale = (aspect) => Math.min(3, Math.max(1, 1.05 / aspect))
const scaled = (pos, target, aspect) => {
  const t = v(target)
  return t.clone().add(v(pos).sub(t).multiplyScalar(fitScale(aspect)))
}

// Owns the camera: cinematic intro, preset view transitions, damped orbit and auto-rotate.
// Presets are eased by exponentially damping position/target, so moves are never abrupt.
export default function CameraRig({ view, autoRotate, onUserInteract }) {
  const controls = useRef()
  const { camera, invalidate, size } = useThree()
  const aspect = size.width / size.height
  const portrait = aspect < 0.9
  const goal = useRef({ pos: v(INTRO_START.pos), target: v(INTRO_START.target), active: false, speed: 2.2 })
  const intro = useRef(true)

  // Intro: start far and high, then glide into the hero view.
  useEffect(() => {
    camera.position.copy(scaled(INTRO_START.pos, INTRO_START.target, aspect))
    const c = controls.current
    if (c) { c.target.copy(v(INTRO_START.target)); c.enabled = false }
    const t = setTimeout(() => {
      goal.current = { pos: scaled(VIEWS.hero.pos, VIEWS.hero.target, aspect), target: v(VIEWS.hero.target), active: true, speed: 1.15 }
      invalidate()
    }, 350)
    return () => clearTimeout(t)
  }, []) // eslint-disable-line react-hooks/exhaustive-deps

  useEffect(() => {
    if (intro.current && view.n === 0) return
    const p = VIEWS[view.id]
    if (!p) return
    goal.current = { pos: scaled(p.pos, p.target, aspect), target: v(p.target), active: true, speed: 3 }
    if (controls.current) controls.current.enabled = false
    invalidate()
  }, [view, invalidate])

  // On phones the controls sheet covers the lower part of the screen: shift the frame so the car sits above it.
  useEffect(() => {
    if (portrait) camera.setViewOffset(size.width, size.height, 0, size.height * 0.14, size.width, size.height)
    else camera.clearViewOffset()
    camera.updateProjectionMatrix()
    invalidate()
  }, [portrait, size.width, size.height, camera, invalidate])

  useFrame((_, dt) => {
    const c = controls.current
    if (!c) return
    const g = goal.current
    if (g.active) {
      const k = 1 - Math.exp(-dt * g.speed)
      // interpolate on the sphere around the target so the move arcs instead of cutting through the car
      const fromOff = camera.position.clone().sub(c.target)
      const toOff = g.pos.clone().sub(g.target)
      const r = fromOff.length() + (toOff.length() - fromOff.length()) * k
      const dir = fromOff.normalize().lerp(toOff.clone().normalize(), k).normalize()
      c.target.lerp(g.target, k)
      camera.position.copy(c.target).addScaledVector(dir, r)
      camera.lookAt(c.target)
      if (camera.position.distanceTo(g.pos) < 0.02 && c.target.distanceTo(g.target) < 0.01) {
        camera.position.copy(g.pos)
        c.target.copy(g.target)
        g.active = false
        intro.current = false
        c.enabled = true
        c.update()
      }
      invalidate()
    } else if (autoRotate) {
      invalidate()
    }
  })

  return (
    <OrbitControls
      ref={controls}
      makeDefault
      enablePan={false}
      enableDamping
      dampingFactor={0.06}
      rotateSpeed={0.6}
      zoomSpeed={0.7}
      minDistance={3.6}
      maxDistance={13 * fitScale(aspect)}
      minPolarAngle={0}
      maxPolarAngle={Math.PI / 2 - 0.03}
      autoRotate={autoRotate}
      autoRotateSpeed={1.6}
      onStart={() => onUserInteract?.()}
    />
  )
}
