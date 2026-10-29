import PaginaPendiente from './PaginaPendiente.jsx'
import ArbolActivosPagina from '../modulos/activos/ArbolActivosPagina.jsx'
import RepuestosPagina from '../modulos/activos/RepuestosPagina.jsx'
import TiposActivoPagina from '../modulos/activos/TiposActivoPagina.jsx'

// Página de cada opción del menú ya implementada por su spec; el resto muestra PaginaPendiente.
// Cada spec añade aquí una línea por ruta (así App.jsx no cambia y no hay conflictos al fusionar).
const PAGINAS = {
  '/activos': ArbolActivosPagina, // spec-001
  '/tipos-activo': TiposActivoPagina, // spec-001
  '/repuestos': RepuestosPagina, // spec-001
}

export default function PaginaDeOpcion({ opcion }) {
  const Pagina = PAGINAS[opcion.ruta]
  return Pagina ? <Pagina /> : <PaginaPendiente titulo={opcion.etiqueta} spec={opcion.spec} />
}
