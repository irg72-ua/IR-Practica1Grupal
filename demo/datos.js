window.DEMO = {
  "completa": "video/demo-completa.mp4",
  "duracion": 1831.56,
  "historias": [
    {
      "id": "01-activos",
      "spec": "001 · Jerarquía de activos y repuestos",
      "titulo": "Jerarquía de activos y catálogo de repuestos",
      "rol": "Administrador de datos maestros (consulta: todos los roles)",
      "historia": "Como administrador de datos maestros quiero <em>organizar los activos en planta › línea › equipo</em> y mantener el catálogo de repuestos, para que cada intervención se asocie al equipo correcto.",
      "escenarios": [
        {
          "titulo": "Árbol planta › línea › equipo con el estado de cada activo",
          "criterio": "HU-01-CA14",
          "t": 9.66
        },
        {
          "titulo": "Alta de una planta, una línea y un activo",
          "criterio": "HU-01-CA1",
          "t": 18.37
        },
        {
          "titulo": "Campos obligatorios",
          "criterio": "HU-01-CA3",
          "t": 54.78
        },
        {
          "titulo": "Código repetido, sin distinguir mayúsculas",
          "criterio": "HU-01-CA2",
          "t": 62.53
        },
        {
          "titulo": "Una línea con activos no se puede eliminar",
          "criterio": "HU-01-CA5",
          "t": 85.04
        },
        {
          "titulo": "Vincular y quitar repuestos admitidos",
          "criterio": "HU-01-CA10, CA12",
          "t": 93.08
        },
        {
          "titulo": "Tipos de activo: nombre repetido y tipo en uso",
          "criterio": "HU-01-CA8, CA9",
          "t": 110.19
        },
        {
          "titulo": "Repuestos: un repuesto con consumos no se elimina",
          "criterio": "HU-01-CA17",
          "t": 128.38
        },
        {
          "titulo": "Retirar un activo con órdenes abiertas (se da de baja) y reactivarlo",
          "criterio": "HU-01-CA6, CA15, CA16",
          "t": 137.23
        },
        {
          "titulo": "El planificador solo consulta: sin tipos, repuestos ni botones de edición",
          "criterio": "HU-01-CA13",
          "t": 161.67
        }
      ],
      "duracion": 176.24,
      "inicio": 0.0,
      "video": "video/01-activos.mp4",
      "poster": "video/01-activos.jpg"
    },
    {
      "id": "02-planes",
      "spec": "002 · Planes preventivos",
      "titulo": "Planes preventivos por tiempo o por horas de uso",
      "rol": "Planificador (lecturas: también el técnico)",
      "historia": "Como planificador quiero <em>definir planes de mantenimiento por tiempo o por horas de uso</em>, con un checklist por tipo de activo, para que las revisiones se hagan cuando tocan.",
      "escenarios": [
        {
          "titulo": "Planes de un activo con su próxima intervención",
          "criterio": "HU-02-CA11",
          "t": 8.73
        },
        {
          "titulo": "Valores fuera de rango y alta de un plan por tiempo",
          "criterio": "HU-02-CA1, CA2, CA17",
          "t": 19.73
        },
        {
          "titulo": "Plan por horas de uso: toma las horas del activo como referencia",
          "criterio": "HU-02-CA4",
          "t": 50.72
        },
        {
          "titulo": "Cambiar el intervalo recalcula la próxima intervención",
          "criterio": "HU-02-CA9",
          "t": 65.55
        },
        {
          "titulo": "Cambiar la periodicidad: de tiempo a horas toma las horas del activo",
          "criterio": "HU-02-CA19",
          "t": 80.27
        },
        {
          "titulo": "De horas a tiempo se exige una fecha de inicio",
          "criterio": "HU-02-CA19",
          "t": 99.16
        },
        {
          "titulo": "Desactivar un plan",
          "criterio": "HU-02-CA10",
          "t": 111.97
        },
        {
          "titulo": "Un activo de baja no admite planes nuevos",
          "criterio": "HU-02-CA3",
          "t": 124.48
        },
        {
          "titulo": "Checklist por tipo de activo: añadir, ordenar, editar y retirar",
          "criterio": "HU-02-CA7, CA8",
          "t": 133.7
        },
        {
          "titulo": "Lectura de horas: se acepta y el contador no puede disminuir",
          "criterio": "HU-02-CA5, CA6",
          "t": 165.47
        },
        {
          "titulo": "Una lectura igual a las horas actuales se acepta",
          "criterio": "HU-02-CA18",
          "t": 189.03
        },
        {
          "titulo": "Activo de baja: sus planes quedan en suspenso",
          "criterio": "HU-02-CA13",
          "t": 200.42
        },
        {
          "titulo": "Al reactivar el activo, sus planes se reanudan solos",
          "criterio": "HU-02-CA14",
          "t": 229.41
        },
        {
          "titulo": "Una lectura actualiza a la vez las horas restantes de todos los planes por horas",
          "criterio": "HU-02-CA15",
          "t": 258.48
        },
        {
          "titulo": "Cambiar un plan no toca su orden ya generada",
          "criterio": "HU-02-CA20",
          "t": 307.11
        },
        {
          "titulo": "Al cerrar la orden con una lectura, esa lectura es la nueva referencia del plan",
          "criterio": "HU-02-CA16",
          "t": 342.02
        },
        {
          "titulo": "Un técnico no puede crear, modificar ni desactivar planes ni checklists",
          "criterio": "HU-02-CA12",
          "t": 389.14
        },
        {
          "titulo": "Otros roles no gestionan planes ni registran lecturas",
          "criterio": "HU-02-CA21, CA22",
          "t": 402.8
        }
      ],
      "duracion": 421.8,
      "inicio": 176.24,
      "video": "video/02-planes.mp4",
      "poster": "video/02-planes.jpg"
    },
    {
      "id": "03-ordenes",
      "spec": "003 · Generación de órdenes de trabajo",
      "titulo": "Generación automática de OT y reparto de la carga",
      "rol": "Planificador",
      "historia": "Como planificador quiero que <em>las órdenes preventivas se generen solas a partir de los planes</em> y poder reajustar la fecha y el técnico según la carga, para repartir el trabajo sin olvidar ninguna revisión.",
      "escenarios": [
        {
          "titulo": "Carga semanal de cada técnico",
          "criterio": "HU-03-CA6",
          "t": 8.77
        },
        {
          "titulo": "Generar las órdenes: se asignan al técnico menos ocupado",
          "criterio": "HU-03-CA1, CA2, CA5",
          "t": 15.17
        },
        {
          "titulo": "Volver a generar no duplica órdenes",
          "criterio": "HU-03-CA3, CA4",
          "t": 33.73
        },
        {
          "titulo": "Detalle de la orden generada, con el checklist copiado del tipo",
          "criterio": "HU-03-CA1",
          "t": 44.31
        },
        {
          "titulo": "Reasignar viendo la ocupación: la carga se actualiza",
          "criterio": "HU-03-CA7",
          "t": 53.98
        },
        {
          "titulo": "Límites del reajuste: sin fechas pasadas y 40 h como máximo",
          "criterio": "HU-03-CA10, CA18",
          "t": 65.5
        },
        {
          "titulo": "Aviso de sobrecarga al pasar de la capacidad semanal",
          "criterio": "HU-03-CA9",
          "t": 84.09
        },
        {
          "titulo": "Vista semanal: la orden de PL-1 (D+3) está en la semana siguiente",
          "criterio": "HU-03-CA6, CA8",
          "t": 96.3
        },
        {
          "titulo": "Cancelar una orden exige un motivo",
          "criterio": "HU-03-CA12, CA11",
          "t": 109.75
        },
        {
          "titulo": "Una orden en curso no se puede reajustar",
          "criterio": "HU-03 · casos límite",
          "t": 132.12
        },
        {
          "titulo": "Órdenes pendientes de asignar",
          "criterio": "HU-03-CA6",
          "t": 138.67
        },
        {
          "titulo": "La prioridad de la orden queda fija aunque cambie la del plan",
          "criterio": "HU-03-CA14",
          "t": 147.08
        },
        {
          "titulo": "Un activo de baja con un plan vencido: sus planes quedan en suspenso",
          "criterio": "HU-03-CA21",
          "t": 167.39
        },
        {
          "titulo": "Fronteras del horizonte: hoy + 7 días entra y una intervención vencida se programa hoy",
          "criterio": "HU-03-CA19, CA20, CA21",
          "t": 209.67
        },
        {
          "titulo": "Una lectura que acerca el plan al límite no genera la orden en ese momento",
          "criterio": "HU-03-CA24",
          "t": 274.56
        },
        {
          "titulo": "La orden aparece, con fecha de hoy, en la siguiente generación",
          "criterio": "HU-03-CA24",
          "t": 317.44
        },
        {
          "titulo": "Con una orden pendiente, una lectura que agota las horas no genera una segunda",
          "criterio": "HU-03-CA25",
          "t": 331.89
        },
        {
          "titulo": "Orden pendiente de un activo de baja: marcada, sin reajustes y sin contar en la carga",
          "criterio": "HU-03-CA22",
          "t": 363.3
        },
        {
          "titulo": "Al reactivar el activo, la orden vuelve a contar en la carga y admite cambios",
          "criterio": "HU-03-CA23",
          "t": 394.06
        },
        {
          "titulo": "El técnico no gestiona órdenes ni carga",
          "criterio": "HU-03-CA13",
          "t": 428.12
        }
      ],
      "duracion": 439.52,
      "inicio": 598.04,
      "video": "video/03-ordenes.mp4",
      "poster": "video/03-ordenes.jpg"
    },
    {
      "id": "04-mis-ordenes",
      "spec": "004 · Consulta de órdenes del técnico",
      "titulo": "El técnico consulta sus órdenes",
      "rol": "Técnico de mantenimiento",
      "historia": "Como técnico quiero <em>ver mis órdenes de trabajo ordenadas por prioridad y con la ubicación del activo</em>, para saber qué hacer primero y dónde.",
      "escenarios": [
        {
          "titulo": "Lista ordenada por prioridad y, a igual prioridad, por fecha",
          "criterio": "HU-04-CA1, CA2",
          "t": 8.93
        },
        {
          "titulo": "Ubicación completa del activo: planta › línea · activo · ubicación",
          "criterio": "HU-04-CA3",
          "t": 16.18
        },
        {
          "titulo": "Orden retrasada",
          "criterio": "HU-04-CA5",
          "t": 25.19
        },
        {
          "titulo": "Filtros «Hoy» y «Esta semana»",
          "criterio": "HU-04-CA6",
          "t": 31.04
        },
        {
          "titulo": "Detalle: checklist, repuestos del activo y ubicación",
          "criterio": "HU-04-CA7",
          "t": 43.2
        },
        {
          "titulo": "La orden de otro técnico no se muestra",
          "criterio": "HU-04-CA9",
          "t": 52.37
        },
        {
          "titulo": "Una orden cerrada ya no está disponible",
          "criterio": "HU-04-CA4",
          "t": 58.77
        },
        {
          "titulo": "Orden correctiva: sin checklist y con los datos de la avería",
          "criterio": "HU-04-CA7",
          "t": 65.12
        },
        {
          "titulo": "Sin órdenes asignadas",
          "criterio": "HU-04-CA8",
          "t": 76.04
        },
        {
          "titulo": "Solo los técnicos ven «Mis órdenes»",
          "criterio": "HU-04-CA10",
          "t": 84.28
        }
      ],
      "duracion": 95.56,
      "inicio": 1037.56,
      "video": "video/04-mis-ordenes.mp4",
      "poster": "video/04-mis-ordenes.jpg"
    },
    {
      "id": "05-ejecucion",
      "spec": "005 · Registro de la ejecución",
      "titulo": "El técnico registra la ejecución de una orden",
      "rol": "Técnico de mantenimiento",
      "historia": "Como técnico quiero <em>registrar el checklist, el tiempo empleado y los repuestos usados</em> al cerrar una orden, para dejar constancia del trabajo hecho.",
      "escenarios": [
        {
          "titulo": "Una orden pendiente solo se puede iniciar, no cerrar",
          "criterio": "HU-05-CA14",
          "t": 9.24
        },
        {
          "titulo": "Iniciar la orden: pasa a «en curso» con la hora de inicio",
          "criterio": "HU-05-CA1",
          "t": 16.73
        },
        {
          "titulo": "«No aplica» exige una observación y no vale en puntos críticos",
          "criterio": "HU-05-CA4",
          "t": 23.3
        },
        {
          "titulo": "Con puntos críticos pendientes no se puede cerrar",
          "criterio": "HU-05-CA3",
          "t": 40.21
        },
        {
          "titulo": "Repuestos: solo los del activo y con cantidad mayor que 0",
          "criterio": "HU-05-CA6, CA7, CA8, CA9",
          "t": 49.21
        },
        {
          "titulo": "El tiempo empleado es obligatorio",
          "criterio": "HU-05-CA5",
          "t": 75.32
        },
        {
          "titulo": "Un tiempo excesivo pide confirmación",
          "criterio": "HU-05 · clarify Q3",
          "t": 85.92
        },
        {
          "titulo": "Cierre correcto: la orden queda completada",
          "criterio": "HU-05-CA2",
          "t": 97.03
        },
        {
          "titulo": "El plan del activo avanza su próxima intervención",
          "criterio": "HU-05-CA10",
          "t": 110.46
        },
        {
          "titulo": "Una orden cerrada no se puede modificar",
          "criterio": "HU-05-CA13",
          "t": 123.83
        },
        {
          "titulo": "No se puede ejecutar la orden de otro técnico",
          "criterio": "HU-05-CA12",
          "t": 133.0
        }
      ],
      "duracion": 141.32,
      "inicio": 1133.12,
      "video": "video/05-ejecucion.mp4",
      "poster": "video/05-ejecucion.jpg"
    },
    {
      "id": "06-averias",
      "spec": "006 · Reporte de averías",
      "titulo": "Reporte de averías y aviso urgente",
      "rol": "Técnico (también el planificador); avisos: planificador",
      "historia": "Como técnico quiero <em>reportar una avería con su gravedad</em>: siempre se crea una orden correctiva y, si es crítica, los planificadores reciben un aviso urgente.",
      "escenarios": [
        {
          "titulo": "Datos obligatorios y fecha de detección no futura",
          "criterio": "HU-06-CA3, CA4",
          "t": 9.45
        },
        {
          "titulo": "Un activo de baja no se puede elegir",
          "criterio": "HU-06-CA5",
          "t": 21.83
        },
        {
          "titulo": "Avería media: orden correctiva sin aviso urgente",
          "criterio": "HU-06-CA1, CA2, CA9",
          "t": 29.34
        },
        {
          "titulo": "Avería crítica: aviso urgente y correctiva con prioridad crítica",
          "criterio": "HU-06-CA6",
          "t": 47.26
        },
        {
          "titulo": "Mis averías: estado, gravedad y orden asociada",
          "criterio": "HU-06-CA10",
          "t": 66.59
        },
        {
          "titulo": "El planificador ve el aviso y lo marca como leído",
          "criterio": "HU-06-CA7, CA8",
          "t": 73.06
        },
        {
          "titulo": "Fiabilidad y administración no reportan averías ni ven avisos",
          "criterio": "HU-06-CA11, CA12",
          "t": 84.95
        }
      ],
      "duracion": 109.28,
      "inicio": 1274.44,
      "video": "video/06-averias.mp4",
      "poster": "video/06-averias.jpg"
    },
    {
      "id": "07-historico",
      "spec": "007 · Histórico de intervenciones",
      "titulo": "Histórico de intervenciones de un activo",
      "rol": "Planificador y responsable de fiabilidad",
      "historia": "Como planificador o responsable de fiabilidad quiero <em>consultar el histórico de intervenciones de un activo</em> con un resumen del periodo, para conocer su historial y decidir sobre él.",
      "escenarios": [
        {
          "titulo": "El buscador incluye los activos dados de baja",
          "criterio": "HU-07-CA17",
          "t": 9.17
        },
        {
          "titulo": "Cabecera, resumen y línea de tiempo del activo",
          "criterio": "HU-07-CA1, CA11, CA14",
          "t": 16.47
        },
        {
          "titulo": "Detalle de una preventiva: checklist con «no aplica», repuestos y observaciones",
          "criterio": "HU-07-CA6",
          "t": 24.04
        },
        {
          "titulo": "Una preventiva hecha por un técnico hoy inactivo",
          "criterio": "HU-07-CA6",
          "t": 33.87
        },
        {
          "titulo": "Correctiva con su avería de origen",
          "criterio": "HU-07-CA7",
          "t": 43.2
        },
        {
          "titulo": "Orden cancelada: en gris y con su motivo",
          "criterio": "HU-07-CA2, CA21",
          "t": 53.02
        },
        {
          "titulo": "Vista de tabla y filtros por tipo",
          "criterio": "HU-07-CA8",
          "t": 62.33
        },
        {
          "titulo": "Filtro por fechas: un periodo futuro no tiene intervenciones",
          "criterio": "HU-07-CA9, CA15",
          "t": 76.2
        },
        {
          "titulo": "Un activo con averías abiertas",
          "criterio": "HU-07-CA3, CA20",
          "t": 87.9
        },
        {
          "titulo": "Un activo dado de baja conserva su histórico",
          "criterio": "HU-07-CA5",
          "t": 98.97
        },
        {
          "titulo": "Un año de historia: prensa de la Planta Valencia",
          "criterio": "HU-07-CA1, CA11",
          "t": 109.97
        },
        {
          "titulo": "Desde la ficha del activo, «Ver histórico»",
          "criterio": "HU-07-CA19, CA12",
          "t": 122.16
        },
        {
          "titulo": "El técnico y el administrador no ven el histórico",
          "criterio": "HU-07-CA13",
          "t": 138.1
        }
      ],
      "duracion": 149.36,
      "inicio": 1383.72,
      "video": "video/07-historico.mp4",
      "poster": "video/07-historico.jpg"
    },
    {
      "id": "08-indicadores",
      "spec": "008 · Indicadores de fiabilidad",
      "titulo": "Indicadores MTBF y MTTR por activo y por línea",
      "rol": "Responsable de fiabilidad (también el planificador)",
      "historia": "Como responsable de fiabilidad quiero <em>ver el MTBF y el MTTR de cada activo y de cada línea</em>, para detectar los equipos y las líneas menos fiables.",
      "escenarios": [
        {
          "titulo": "MTBF y MTTR por activo en los últimos 12 meses",
          "criterio": "HU-08-CA1, CA2",
          "t": 8.89
        },
        {
          "titulo": "Activo sin fallos y activo con averías abiertas",
          "criterio": "HU-08-CA3, CA4",
          "t": 19.98
        },
        {
          "titulo": "Filtrar por planta: Planta Valencia",
          "criterio": "HU-08-CA10",
          "t": 28.96
        },
        {
          "titulo": "Ordenar por MTBF: primero el que más falla",
          "criterio": "HU-08-CA5",
          "t": 36.79
        },
        {
          "titulo": "Indicadores por línea y desglose de sus activos",
          "criterio": "HU-08-CA6, CA7",
          "t": 44.1
        },
        {
          "titulo": "Cambiar el periodo recalcula las cifras",
          "criterio": "HU-08-CA8",
          "t": 55.09
        },
        {
          "titulo": "El periodo no puede acabar en el futuro",
          "criterio": "HU-08-CA9",
          "t": 65.57
        },
        {
          "titulo": "El planificador también los ve; el técnico no",
          "criterio": "HU-08-CA11, CA12",
          "t": 73.07
        }
      ],
      "duracion": 87.8,
      "inicio": 1533.08,
      "video": "video/08-indicadores.mp4",
      "poster": "video/08-indicadores.jpg"
    },
    {
      "id": "09-flujo",
      "spec": "Recorrido integrado · las 8 historias",
      "titulo": "Flujo completo: de la generación al indicador",
      "rol": "Planificador, técnico, responsable de fiabilidad y administrador",
      "historia": "Un mismo activo recorre las ocho historias: <em>se genera su orden preventiva, el técnico la ejecuta, reporta una avería crítica, se repara</em> y el histórico y los indicadores lo reflejan. Al final, un caso de error, permiso y estado con un activo dado de baja.",
      "escenarios": [
        {
          "titulo": "El planificador genera las órdenes y la de CMP-01 se asigna a Carla",
          "criterio": "HU-03",
          "t": 9.42
        },
        {
          "titulo": "La técnica ve la orden en «Mis órdenes», con prioridad y ubicación",
          "criterio": "HU-04",
          "t": 23.38
        },
        {
          "titulo": "La ejecuta: checklist, tiempo y cierre; el plan por horas se actualiza",
          "criterio": "HU-05 (con HU-02)",
          "t": 34.26
        },
        {
          "titulo": "Reporta una avería CRÍTICA del mismo activo: aviso urgente y activo en avería",
          "criterio": "HU-06 (con HU-01)",
          "t": 57.86
        },
        {
          "titulo": "El planificador recibe el aviso y asigna la correctiva",
          "criterio": "HU-06, HU-03",
          "t": 81.53
        },
        {
          "titulo": "La correctiva sale la primera; al cerrarla, avería resuelta y activo operativo",
          "criterio": "HU-04, HU-05, HU-06",
          "t": 101.15
        },
        {
          "titulo": "El histórico muestra las dos intervenciones y la avería ya cerrada",
          "criterio": "HU-07",
          "t": 138.39
        },
        {
          "titulo": "Los indicadores cuentan el fallo nuevo y su tiempo de reparación",
          "criterio": "HU-08",
          "t": 151.72
        },
        {
          "titulo": "Error, permiso y estado: activo de baja con una orden pendiente",
          "criterio": "HU-01 → HU-03, HU-04, HU-05",
          "t": 164.83
        }
      ],
      "duracion": 210.68,
      "inicio": 1620.88,
      "video": "video/09-flujo.mp4",
      "poster": "video/09-flujo.jpg"
    }
  ],
  "corto": {
    "video": "video/corto.mp4",
    "poster": "video/corto.jpg",
    "duracion": 17.92,
    "titulo": "SI-12 en 18 segundos",
    "historia": "Cuatro historias seguidas: generar órdenes, consultarlas, ejecutarlas y verlas en el histórico.",
    "escenarios": [
      {
        "titulo": "Se generan las órdenes preventivas",
        "criterio": "HU-03 · Generación de OT",
        "t": 0.0
      },
      {
        "titulo": "La técnica ve su orden con prioridad y ubicación",
        "criterio": "HU-04 · Mis órdenes",
        "t": 3.98
      },
      {
        "titulo": "Ejecuta el checklist y cierra la orden",
        "criterio": "HU-05 · Registro de la ejecución",
        "t": 8.68
      },
      {
        "titulo": "La intervención ya está en el histórico del activo",
        "criterio": "HU-07 · Histórico",
        "t": 13.73
      }
    ]
  },
  "generado": "2026-11-21T19:35:41+01:00"
};
