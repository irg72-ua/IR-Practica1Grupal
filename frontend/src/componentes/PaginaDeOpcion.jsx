import PaginaPendiente from './PaginaPendiente.jsx'
import ArbolActivosPagina from '../modulos/activos/ArbolActivosPagina.jsx'
import RepuestosPagina from '../modulos/activos/RepuestosPagina.jsx'
import TiposActivoPagina from '../modulos/activos/TiposActivoPagina.jsx'
import PlanesPagina from '../modulos/planes/PlanesPagina.jsx'
import ChecklistsPagina from '../modulos/planes/ChecklistsPagina.jsx'
import OrdenesPagina from '../modulos/ordenes/OrdenesPagina.jsx'
import HistoricoPagina from '../modulos/historico/HistoricoPagina.jsx'
import ReportarAveriaPagina from '../modulos/averias/ReportarAveriaPagina.jsx'
import MisAveriasPagina from '../modulos/averias/MisAveriasPagina.jsx'
import AvisosPagina from '../modulos/avisos/AvisosPagina.jsx'
import IndicadoresPagina from '../modulos/indicadores/IndicadoresPagina.jsx'

// Página de cada opción del menú ya implementada por su spec; el resto muestra PaginaPendiente.
// Cada spec añade aquí una línea por ruta (así App.jsx no cambia y no hay conflictos al fusionar).
const PAGINAS = {
  '/activos': ArbolActivosPagina, // spec-001
  '/tipos-activo': TiposActivoPagina, // spec-001
  '/repuestos': RepuestosPagina, // spec-001
  '/planes': PlanesPagina, // spec-002
  '/checklists': ChecklistsPagina, // spec-002
  '/ordenes': OrdenesPagina, // spec-003
  '/historico': HistoricoPagina, // spec-007
  '/averias/nueva': ReportarAveriaPagina, // spec-006
  '/averias/mias': MisAveriasPagina, // spec-006
  '/avisos': AvisosPagina, // spec-006
  '/indicadores': IndicadoresPagina, // spec-008
}

export default function PaginaDeOpcion({ opcion }) {
  const Pagina = PAGINAS[opcion.ruta]
  return Pagina ? <Pagina /> : <PaginaPendiente titulo={opcion.etiqueta} spec={opcion.spec} />
}
