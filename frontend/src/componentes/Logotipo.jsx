// Logotipo de SI-12: engranaje de acero con una llave naranja cruzada (SVG en línea, sin ficheros).
// Es decorativo: el nombre de la aplicación siempre va como texto al lado.

const DIENTES = Array.from({ length: 8 }, (_, i) => i * 45)

export function Engranaje({ className, style }) {
  return (
    <svg className={className} style={style} viewBox="0 0 100 100" aria-hidden="true" focusable="false">
      <g fill="currentColor">
        {DIENTES.map((angulo) => (
          <rect key={angulo} x="42" y="2" width="16" height="20" rx="3" transform={`rotate(${angulo} 50 50)`} />
        ))}
        <circle cx="50" cy="50" r="34" />
      </g>
      <circle cx="50" cy="50" r="14" fill="var(--si12-acero, #1f2933)" />
    </svg>
  )
}

export default function Logotipo({ tamano = 36 }) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 48 48" aria-hidden="true" focusable="false" style={{ flex: 'none' }}>
      <rect width="48" height="48" rx="10" fill="#323f4b" />
      <g transform="translate(24 24)">
        <g fill="#cbd2d9">
          {DIENTES.map((angulo) => (
            <rect key={angulo} x="-3.2" y="-16" width="6.4" height="7" rx="1.4" transform={`rotate(${angulo})`} />
          ))}
          <circle r="11.5" />
        </g>
        <circle r="5" fill="#323f4b" />
        {/* Llave fija cruzada en diagonal. */}
        <g transform="rotate(-45)" fill="#f97316">
          <rect x="-2.4" y="-6" width="4.8" height="22" rx="2.2" />
          <path d="M0 -19 a7 7 0 1 1 -0.01 0 Z M-2.6 -19 h5.2 v6 h-5.2 Z" fillRule="evenodd" />
        </g>
      </g>
    </svg>
  )
}
