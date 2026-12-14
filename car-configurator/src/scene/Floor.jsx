import { ContactShadows, MeshReflectorMaterial } from '@react-three/drei'

export default function Floor({ isMobile }) {
  return (
    <group>
      {/* Blurred mirror floor for soft reflections under the car */}
      <mesh rotation-x={-Math.PI / 2} position={[0, -0.002, 0]} receiveShadow>
        <circleGeometry args={[30, 64]} />
        <MeshReflectorMaterial
          color="#0a0b0d"
          metalness={0.6}
          roughness={0.9}
          mirror={0.5}
          blur={[320, 90]}
          mixBlur={1}
          mixStrength={isMobile ? 18 : 28}
          mixContrast={1.2}
          resolution={isMobile ? 512 : 1024}
          depthScale={0.6}
          minDepthThreshold={0.4}
          maxDepthThreshold={1.3}
        />
      </mesh>
      <ContactShadows position={[0, 0.003, 0]} opacity={0.75} scale={11} blur={2.4} far={2.2} resolution={isMobile ? 512 : 1024} frames={1} />
    </group>
  )
}
