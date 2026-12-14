import { CAR } from './car.js'

// Normally the GLB is served as a plain file. Hosts that can't serve .glb (VITE_MODEL_B64=1 build)
// ship it as base64 text instead; decode it into a blob URL before the scene loads.
export async function resolveModelUrl() {
  if (!import.meta.env.VITE_MODEL_B64) return
  const res = await fetch(`${import.meta.env.BASE_URL}models/car.b64.txt`)
  const bin = atob((await res.text()).trim())
  const bytes = Uint8Array.from(bin, (c) => c.charCodeAt(0))
  CAR.modelUrl = URL.createObjectURL(new Blob([bytes], { type: 'model/gltf-binary' }))
}
