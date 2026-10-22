import { Result } from 'antd'

// Marcador de las pantallas que todavía no existen: cada una la implementa su spec.
export default function PaginaPendiente({ titulo, spec }) {
  return <Result status="info" title={titulo} subTitle={`Pendiente de implementar en ${spec}.`} />
}
