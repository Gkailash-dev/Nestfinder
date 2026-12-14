import { Environment, Lightformer } from '@react-three/drei'

// Procedural HDR-style studio: softboxes rendered into a PMREM environment map,
// so paint and glass pick up long, clean reflections without an external HDR download.
export default function Studio() {
  return (
    <>
      <Environment resolution={512} frames={1} environmentIntensity={1}>
        <color attach="background" args={['#050506']} />
        {/* overhead strip softboxes */}
        <Lightformer form="rect" intensity={4} position={[0, 6, 0]} rotation-x={Math.PI / 2} scale={[10, 3, 1]} />
        <Lightformer form="rect" intensity={2.5} position={[0, 6, -6]} rotation-x={Math.PI / 2} scale={[12, 1.2, 1]} />
        <Lightformer form="rect" intensity={2.5} position={[0, 6, 6]} rotation-x={Math.PI / 2} scale={[12, 1.2, 1]} />
        {/* side walls */}
        <Lightformer form="rect" intensity={3} position={[-8, 2, 0]} rotation-y={Math.PI / 2} scale={[14, 2.5, 1]} />
        <Lightformer form="rect" intensity={3} position={[8, 2, 0]} rotation-y={-Math.PI / 2} scale={[14, 2.5, 1]} />
        {/* rim strips front/back */}
        <Lightformer form="rect" intensity={2} position={[0, 1.5, -9]} scale={[14, 1.5, 1]} />
        <Lightformer form="rect" intensity={2} position={[0, 1.5, 9]} rotation-y={Math.PI} scale={[14, 1.5, 1]} />
        {/* warm accent */}
        <Lightformer form="circle" intensity={1.5} color="#ffb98a" position={[-6, 4, 6]} scale={3} />
      </Environment>
      <directionalLight
        position={[4, 8, 5]}
        intensity={1.1}
        castShadow
        shadow-mapSize={[1024, 1024]}
        shadow-bias={-0.0004}
        shadow-camera-left={-6}
        shadow-camera-right={6}
        shadow-camera-top={6}
        shadow-camera-bottom={-6}
        shadow-camera-near={1}
        shadow-camera-far={20}
      />
      <directionalLight position={[-6, 3, -5]} intensity={0.5} color="#9bb7ff" />
    </>
  )
}
