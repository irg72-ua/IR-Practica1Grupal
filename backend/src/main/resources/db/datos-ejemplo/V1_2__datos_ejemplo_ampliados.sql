-- =====================================================================================
-- Datos de ejemplo AMPLIADOS de SI-12 (specs/000-base-comun/data-model.md §4.5). Solo perfil
-- dev. Se aplica después de V1_1 y no cambia ninguna fila de V1_1.
-- Objetivo: que la demo no quede vacía. Añade la Planta Valencia con 3 líneas y 16 activos,
-- un plan activo por activo y 12 meses de historia cerrada (preventivas completadas y
-- averías resueltas con su correctiva), para el histórico (HU-07) y MTBF/MTTR (HU-08).
-- Reglas para no romper las demos de V1_1:
--   * sin técnicos nuevos y sin órdenes abiertas nuevas (la carga de HU-03 no cambia);
--   * todos los planes nuevos quedan fuera del horizonte de generación: los de tiempo vencen
--     en D+14 o más tarde (horizonte 7 días) y a los de horas les faltan 180 h o más (umbral
--     50 h), así que «Generar órdenes» sigue creando solo las 2 de V1_1 (PL-1 y PL-4);
--   * sin averías abiertas: los activos nuevos están todos OPERATIVO.
-- Fechas relativas a CURRENT_DATE (D), como en V1_1. Todo se referencia por clave natural.
-- =====================================================================================

-- ---------- Planta, líneas y activos ----------
INSERT INTO planta (nombre) VALUES ('Planta Valencia');

INSERT INTO linea (planta_id, nombre)
SELECT p.id, l.nombre
FROM (VALUES ('Mecanizado'), ('Soldadura'), ('Expedición')) AS l(nombre)
CROSS JOIN planta p
WHERE p.nombre = 'Planta Valencia';

INSERT INTO activo (codigo, nombre, tipo_id, linea_id, ubicacion, estado, horas_uso, fecha_alta, fecha_baja)
SELECT a.codigo, a.nombre, t.id, l.id, a.ubicacion, 'OPERATIVO', a.horas, a.alta, NULL
FROM (VALUES
    ('PRN-11', 'Prensa hidráulica 400 t',          'Prensa hidráulica',    'Mecanizado', 'Nave V1, puesto 1',            7400, current_date - interval '3 years'),
    ('PRN-12', 'Prensa hidráulica 160 t',          'Prensa hidráulica',    'Mecanizado', 'Nave V1, puesto 5',            4100, current_date - interval '3 years'),
    ('PRN-13', 'Prensa de rebarbado 80 t',         'Prensa hidráulica',    'Mecanizado', 'Nave V1, puesto 9',            2650, current_date - interval '3 years'),
    ('CMP-11', 'Compresor de tornillo 37 kW',      'Compresor',            'Mecanizado', 'Nave V1, sala de compresores', 8420, current_date - interval '3 years'),
    ('CNV-11', 'Cinta de alimentación de chapa',   'Cinta transportadora', 'Mecanizado', 'Nave V1, entrada de bobinas',  0,    current_date - interval '3 years'),
    ('CNV-12', 'Cinta de evacuación de virutas',   'Cinta transportadora', 'Mecanizado', 'Nave V1, foso de virutas',     0,    current_date - interval '3 years'),
    ('PRN-14', 'Prensa de embutición 200 t',       'Prensa hidráulica',    'Soldadura',  'Nave V2, puesto 2',            5300, current_date - interval '3 years'),
    ('CMP-12', 'Compresor de tornillo 22 kW',      'Compresor',            'Soldadura',  'Nave V2, exterior sur',        6350, current_date - interval '3 years'),
    ('CMP-13', 'Compresor de pistón 7,5 kW',       'Compresor',            'Soldadura',  'Nave V2, célula robotizada 3', 3900, current_date - interval '3 years'),
    ('CNV-13', 'Cinta de la célula de soldadura',  'Cinta transportadora', 'Soldadura',  'Nave V2, células 1 a 4',       0,    current_date - interval '3 years'),
    ('CNV-14', 'Cinta de inspección visual',       'Cinta transportadora', 'Soldadura',  'Nave V2, puesto de calidad',   0,    current_date - interval '3 years'),
    ('CNV-15', 'Cinta de paletizado',              'Cinta transportadora', 'Expedición', 'Nave V3, muelle 1',            0,    current_date - interval '3 years'),
    ('CNV-16', 'Cinta de embalaje',                'Cinta transportadora', 'Expedición', 'Nave V3, zona de embalaje',    0,    current_date - interval '3 years'),
    ('CMP-14', 'Compresor de la paletizadora',     'Compresor',            'Expedición', 'Nave V3, muelle 1',            2210, current_date - interval '3 years'),
    ('PRN-15', 'Prensa compactadora de cartón',    'Prensa hidráulica',    'Expedición', 'Nave V3, zona de residuos',    1200, current_date - interval '3 years'),
    -- Alta reciente: solo 6 meses de horas de alta en el periodo por defecto (spec-008).
    ('CNV-17', 'Cinta de carga de camiones',       'Cinta transportadora', 'Expedición', 'Nave V3, muelles 2 y 3',       0,    current_date - interval '6 months')
) AS a(codigo, nombre, tipo, linea, ubicacion, horas, alta)
JOIN tipo_activo t ON t.nombre = a.tipo
JOIN linea l ON l.nombre = a.linea
JOIN planta p ON p.id = l.planta_id AND p.nombre = 'Planta Valencia';

-- Repuestos vinculados según el tipo del activo (se consumen en las intervenciones de abajo).
INSERT INTO activo_repuesto (activo_id, repuesto_id)
SELECT a.id, r.id
FROM activo a
JOIN tipo_activo t ON t.id = a.tipo_id
JOIN linea l ON l.id = a.linea_id
JOIN planta p ON p.id = l.planta_id AND p.nombre = 'Planta Valencia'
JOIN (VALUES
    ('Prensa hidráulica',    'FLT-ACE'), ('Prensa hidráulica',    'ACE-HLP46'), ('Prensa hidráulica', 'JNT-PRN'),
    ('Compresor',            'FLT-AIR'), ('Compresor',            'FLT-ACE'),   ('Compresor',         'MOT-075'),
    ('Cinta transportadora', 'CRR-CNV'), ('Cinta transportadora', 'RD-6204'),   ('Cinta transportadora', 'GRS-EP2'),
    ('Cinta transportadora', 'MOT-075')
) AS v(tipo, repuesto) ON v.tipo = t.nombre
JOIN repuesto r ON r.codigo = v.repuesto;

-- Una lectura de contador por cada activo nuevo con horas > 0, como en V1_1.
INSERT INTO activo_lectura_contador (activo_id, fecha_hora, valor_horas, usuario_id)
SELECT a.id, (current_date - 1) + time '09:30', a.horas_uso, (SELECT id FROM usuario WHERE username = 'planificador')
FROM activo a
JOIN linea l ON l.id = a.linea_id
JOIN planta p ON p.id = l.planta_id AND p.nombre = 'Planta Valencia'
WHERE a.horas_uso > 0;

-- ---------- Planes (uno por activo, todos ACTIVO y fuera del horizonte) ----------
-- paso = días entre preventivas del histórico (en los de tiempo, el propio intervalo);
-- ultima = días desde la última preventiva (fecha_ultima_ejecucion = D − ultima).
-- Tiempo: próxima = D − ultima + intervalo ≥ D+14. Horas: restantes = ultimas_horas + intervalo − horas_uso.
CREATE TEMPORARY TABLE tmp_plan_v12 (
    activo        varchar(30),
    descripcion   varchar(255),
    tipo          varchar(10),
    intervalo     integer,
    paso          integer,
    ultima        integer,
    referencia    numeric,
    ultimas_horas numeric,
    duracion      numeric,
    prioridad     varchar(10),
    repuesto      varchar(30),
    cantidad      numeric
);

INSERT INTO tmp_plan_v12 VALUES
    -- Horas: restantes 800, 650, 180 y 290 h.
    ('PRN-11', 'Cambio de aceite de la prensa 400 t cada 2.000 h', 'HORAS',  2000, 120, 50, 0,    6200, 4.0, 'ALTA',  'ACE-HLP46', 40.0),
    ('CMP-12', 'Mantenimiento del compresor 22 kW cada 1.000 h',   'HORAS',  1000, 60,  25, 0,    6000, 2.0, 'MEDIA', 'FLT-ACE',   1.0),
    ('CMP-11', 'Mantenimiento del compresor 37 kW cada 500 h',     'HORAS',  500,  30,  18, 0,    8100, 1.5, 'ALTA',  'FLT-AIR',   1.0),
    ('CMP-14', 'Revisión del compresor de la paletizadora 500 h',  'HORAS',  500,  45,  20, 0,    2000, 1.0, 'MEDIA', 'FLT-AIR',   1.0),
    -- Tiempo: próxima en D+18, D+25, D+16, D+45, D+20, D+15, D+21, D+18, D+60, D+14, D+32 y D+16.
    ('PRN-12', 'Revisión mensual de la prensa 160 t',              'TIEMPO', 30,   30,  12, NULL, NULL, 2.0, 'ALTA',  'FLT-ACE',   1.0),
    ('PRN-13', 'Revisión bimestral de la prensa de rebarbado',     'TIEMPO', 60,   60,  35, NULL, NULL, 2.0, 'MEDIA', 'ACE-HLP46', 2.0),
    ('PRN-14', 'Revisión mensual de la prensa de embutición',      'TIEMPO', 30,   30,  14, NULL, NULL, 2.5, 'ALTA',  'FLT-ACE',   1.0),
    ('PRN-15', 'Revisión trimestral de la compactadora',           'TIEMPO', 90,   90,  45, NULL, NULL, 1.5, 'BAJA',  'ACE-HLP46', 2.0),
    ('CMP-13', 'Revisión bimestral del compresor de pistón',       'TIEMPO', 60,   60,  40, NULL, NULL, 1.5, 'MEDIA', 'FLT-AIR',   1.0),
    ('CNV-11', 'Revisión mensual de la cinta de chapa',            'TIEMPO', 30,   30,  15, NULL, NULL, 1.0, 'MEDIA', 'GRS-EP2',   0.5),
    ('CNV-12', 'Limpieza y engrase de la cinta de virutas',        'TIEMPO', 30,   30,  9,  NULL, NULL, 1.5, 'MEDIA', 'GRS-EP2',   0.5),
    ('CNV-13', 'Revisión mensual de la cinta de soldadura',        'TIEMPO', 30,   30,  12, NULL, NULL, 1.0, 'ALTA',  'GRS-EP2',   0.5),
    ('CNV-14', 'Revisión trimestral de la cinta de inspección',    'TIEMPO', 90,   90,  30, NULL, NULL, 1.0, 'BAJA',  'GRS-EP2',   0.25),
    ('CNV-15', 'Revisión mensual de la cinta de paletizado',       'TIEMPO', 30,   30,  16, NULL, NULL, 1.0, 'MEDIA', 'GRS-EP2',   0.5),
    ('CNV-16', 'Revisión bimestral de la cinta de embalaje',       'TIEMPO', 60,   60,  28, NULL, NULL, 1.0, 'BAJA',  'GRS-EP2',   0.25),
    ('CNV-17', 'Revisión mensual de la cinta de carga',            'TIEMPO', 30,   30,  14, NULL, NULL, 1.0, 'MEDIA', 'GRS-EP2',   0.5);

INSERT INTO plan_preventivo (activo_id, descripcion, tipo_periodicidad, intervalo, fecha_inicio, horas_referencia,
                             duracion_estimada_horas, prioridad, estado, fecha_ultima_ejecucion, horas_ultima_ejecucion)
SELECT a.id, p.descripcion, p.tipo, p.intervalo,
       CASE WHEN p.tipo = 'TIEMPO' THEN greatest(current_date - 400, a.fecha_alta::date) END,
       CASE WHEN p.tipo = 'HORAS' THEN p.referencia END,
       p.duracion, p.prioridad, 'ACTIVO', current_date - p.ultima, p.ultimas_horas
FROM tmp_plan_v12 p
JOIN activo a ON a.codigo = p.activo;

-- ---------- Preventivas COMPLETADAS de los últimos 12 meses ----------
-- Una cada «paso» días hacia atrás desde la última, sin pasar de D−365 ni de la fecha de alta.
-- tecnico4 (hoy inactivo) firma algunas de hace más de 6 meses (HU-07: técnico dado de baja).
CREATE TEMPORARY TABLE tmp_prev_v12 AS
SELECT pl.id AS plan_id, pl.activo_id, a.tipo_id, p.prioridad, p.duracion, p.repuesto, p.cantidad, s.k,
       current_date - p.ultima - s.k * p.paso AS fecha,
       CASE
           WHEN current_date - p.ultima - s.k * p.paso < current_date - 180 AND (s.k + pl.id) % 4 = 0 THEN 'tecnico4'
           WHEN (s.k + pl.id) % 3 = 0 THEN 'tecnico1'
           WHEN (s.k + pl.id) % 3 = 1 THEN 'tecnico2'
           ELSE 'tecnico3'
       END AS tecnico
FROM tmp_plan_v12 p
JOIN activo a ON a.codigo = p.activo
JOIN plan_preventivo pl ON pl.activo_id = a.id AND pl.descripcion = p.descripcion
CROSS JOIN LATERAL generate_series(0, 365 / p.paso) AS s(k)
WHERE current_date - p.ultima - s.k * p.paso >= greatest(current_date - 365, a.fecha_alta::date);

INSERT INTO orden_trabajo (tipo, activo_id, plan_id, descripcion, prioridad, fecha_programada, duracion_estimada_horas,
                           tecnico_id, estado, fecha_creacion)
SELECT 'PREVENTIVA', v.activo_id, v.plan_id, pl.descripcion, v.prioridad, v.fecha, v.duracion, u.id, 'COMPLETADA',
       (v.fecha - 5) + time '06:00'
FROM tmp_prev_v12 v
JOIN plan_preventivo pl ON pl.id = v.plan_id
JOIN usuario u ON u.username = v.tecnico;

-- Checklist vigente del tipo, copiado en cada orden.
INSERT INTO orden_checklist (orden_id, posicion, texto, critico)
SELECT o.id, ci.posicion, ci.texto, ci.critico
FROM tmp_prev_v12 v
JOIN orden_trabajo o ON o.plan_id = v.plan_id AND o.fecha_programada = v.fecha
JOIN checklist_item ci ON ci.tipo_activo_id = v.tipo_id AND ci.vigente;

-- Registro: empieza entre las 8:00 y las 10:00 y dura lo estimado ± unos minutos.
INSERT INTO registro_ejecucion (orden_id, tecnico_id, tecnico_nombre, inicio, fin, minutos_empleados, observaciones)
SELECT o.id, u.id, u.nombre_completo, x.inicio, x.inicio + make_interval(mins => x.minutos), x.minutos,
       CASE v.k % 4
           WHEN 0 THEN 'Revisión completa sin incidencias.'
           WHEN 1 THEN 'Todo correcto. Repuesto sustituido según el plan.'
           WHEN 2 THEN 'Sin incidencias; se recomienda vigilar el desgaste en la próxima revisión.'
           ELSE 'Revisión hecha dentro del tiempo previsto.'
       END
FROM tmp_prev_v12 v
JOIN orden_trabajo o ON o.plan_id = v.plan_id AND o.fecha_programada = v.fecha
JOIN usuario u ON u.username = v.tecnico
CROSS JOIN LATERAL (SELECT v.fecha + time '08:00' + make_interval(hours => (v.k % 3)) AS inicio,
                           (v.duracion * 60)::integer - 10 + (v.k % 4) * 10 AS minutos) AS x;

-- Todos los puntos HECHO, salvo el engrase (punto 2, no crítico) de algunas cintas («no aplica» con motivo).
INSERT INTO ejecucion_resultado_punto (registro_id, posicion, resultado, observacion)
SELECT r.id, oc.posicion,
       CASE WHEN v.k % 5 = 4 AND oc.posicion = 2 AND t.nombre = 'Cinta transportadora' THEN 'NO_APLICA' ELSE 'HECHO' END,
       CASE WHEN v.k % 5 = 4 AND oc.posicion = 2 AND t.nombre = 'Cinta transportadora'
            THEN 'Línea parada por producción; se comprueba en la siguiente revisión.' END
FROM tmp_prev_v12 v
JOIN orden_trabajo o ON o.plan_id = v.plan_id AND o.fecha_programada = v.fecha
JOIN registro_ejecucion r ON r.orden_id = o.id
JOIN orden_checklist oc ON oc.orden_id = o.id
JOIN tipo_activo t ON t.id = v.tipo_id;

INSERT INTO consumo_repuesto (registro_id, repuesto_id, cantidad)
SELECT r.id, rp.id, v.cantidad
FROM tmp_prev_v12 v
JOIN orden_trabajo o ON o.plan_id = v.plan_id AND o.fecha_programada = v.fecha
JOIN registro_ejecucion r ON r.orden_id = o.id
JOIN repuesto rp ON rp.codigo = v.repuesto;

-- ---------- Averías RESUELTAS de los últimos 12 meses, con su correctiva COMPLETADA ----------
-- minutos = reparación (fecha_resolucion − fecha_deteccion), que es lo que mide el MTTR.
-- CNV-14, CNV-16 y PRN-15 no tienen averías («Sin fallos en el periodo» en spec-008).
CREATE TEMPORARY TABLE tmp_averia_v12 (
    codigo      varchar(10),
    activo      varchar(30),
    dias        integer,
    hora        time,
    minutos     integer,
    gravedad    varchar(10),
    reporta     varchar(50),
    tecnico     varchar(50),
    repuesto    varchar(30),
    cantidad    numeric,
    descripcion varchar(255),
    trabajo     varchar(255)
);

INSERT INTO tmp_averia_v12 VALUES
    -- Mecanizado
    ('AV-V01', 'PRN-11', 340, '07:30', 180, 'MEDIA',   'tecnico1', 'tecnico1', 'JNT-PRN',   1.0,  'fuga en el latiguillo del cilindro de retorno',   'Sustituido el latiguillo y sus juntas.'),
    ('AV-V02', 'PRN-11', 262, '10:00', 330, 'ALTA',    'tecnico2', 'tecnico2', 'ACE-HLP46', 20.0, 'sobrecalentamiento del aceite hidráulico',        'Limpiado el intercambiador y renovado el aceite.'),
    ('AV-V03', 'PRN-11', 181, '06:15', 540, 'CRITICA', 'tecnico3', 'tecnico1', 'JNT-PRN',   2.0,  'rotura de la junta del cilindro principal',       'Desmontado el cilindro y cambiadas las juntas.'),
    ('AV-V04', 'PRN-11', 96,  '11:00', 90,  'BAJA',    'tecnico3', 'tecnico3', 'FLT-ACE',   1.0,  'el manómetro marca presión irregular',            'Filtro de aceite colmatado; sustituido.'),
    ('AV-V05', 'PRN-11', 33,  '08:00', 240, 'MEDIA',   'tecnico2', 'tecnico2', 'ACE-HLP46', 5.0,  'golpes en la válvula proporcional',               'Purgado el circuito y ajustada la válvula.'),
    ('AV-V06', 'PRN-12', 300, '09:00', 120, 'MEDIA',   'tecnico1', 'tecnico1', 'JNT-PRN',   1.0,  'goteo de aceite bajo la mesa',                    'Cambiada la junta de la mesa.'),
    ('AV-V07', 'PRN-12', 150, '13:00', 240, 'ALTA',    'tecnico2', 'tecnico3', 'ACE-HLP46', 10.0, 'pérdida de presión en el ciclo de bajada',        'Reparada la fuga y repuesto el aceite.'),
    ('AV-V08', 'PRN-12', 45,  '07:00', 150, 'MEDIA',   'tecnico1', 'tecnico2', 'FLT-ACE',   1.0,  'alarma de filtro de retorno',                     'Filtro de retorno sustituido.'),
    ('AV-V09', 'CMP-11', 320, '06:30', 180, 'ALTA',    'tecnico3', 'tecnico1', 'FLT-AIR',   1.0,  'caída de caudal de aire comprimido',              'Filtro de aspiración obstruido; sustituido.'),
    ('AV-V10', 'CMP-11', 210, '10:30', 120, 'MEDIA',   'tecnico1', 'tecnico2', 'FLT-ACE',   1.0,  'aceite en el aire de salida',                     'Cambiado el filtro separador de aceite.'),
    ('AV-V11', 'CMP-11', 120, '05:45', 420, 'CRITICA', 'tecnico2', 'tecnico3', 'MOT-075',   1.0,  'parada por fallo del ventilador de refrigeración', 'Sustituido el motor del ventilador.'),
    ('AV-V12', 'CMP-11', 25,  '12:00', 60,  'BAJA',    'tecnico3', 'tecnico3', 'FLT-AIR',   1.0,  'ruido en la toma de aire',                        'Fijada la carcasa y cambiado el filtro.'),
    ('AV-V13', 'CNV-11', 270, '08:30', 60,  'BAJA',    'tecnico2', 'tecnico2', 'GRS-EP2',   0.5,  'chirrido en los rodillos de entrada',             'Engrasados los rodamientos.'),
    ('AV-V14', 'CNV-11', 80,  '14:00', 120, 'MEDIA',   'tecnico1', 'tecnico1', 'CRR-CNV',   1.0,  'la correa se desvía hacia un lado',               'Sustituida la correa y alineados los rodillos.'),
    ('AV-V15', 'CNV-12', 310, '09:15', 90,  'MEDIA',   'tecnico3', 'tecnico3', 'RD-6204',   2.0,  'atascos frecuentes de virutas',                   'Cambiados los rodamientos del tambor de cola.'),
    ('AV-V16', 'CNV-12', 190, '11:30', 45,  'BAJA',    'tecnico1', 'tecnico1', 'GRS-EP2',   0.25, 'arranque lento por la mañana',                    'Engrasado y ajustado el tensor.'),
    ('AV-V17', 'CNV-12', 60,  '07:45', 180, 'ALTA',    'tecnico2', 'tecnico2', 'MOT-075',   1.0,  'el motor de arrastre se calienta y para',         'Sustituido el motor de arrastre.'),
    ('AV-V18', 'PRN-13', 230, '10:00', 120, 'MEDIA',   'tecnico3', 'tecnico1', 'JNT-PRN',   1.0,  'fuga en el cilindro de rebarbado',                'Cambiadas las juntas del cilindro.'),
    -- Soldadura
    ('AV-V19', 'PRN-14', 280, '06:00', 360, 'ALTA',    'tecnico1', 'tecnico2', 'ACE-HLP46', 15.0, 'la prensa no completa la embutición',             'Reparada la bomba y repuesto el aceite.'),
    ('AV-V20', 'PRN-14', 70,  '09:30', 180, 'MEDIA',   'tecnico2', 'tecnico3', 'FLT-ACE',   1.0,  'vibraciones en el cabezal',                       'Apretados los anclajes y cambiado el filtro.'),
    ('AV-V21', 'CMP-12', 250, '08:00', 120, 'MEDIA',   'tecnico3', 'tecnico1', 'FLT-AIR',   1.0,  'el compresor arranca y para continuamente',       'Ajustado el presostato y cambiado el filtro.'),
    ('AV-V22', 'CMP-12', 110, '11:00', 270, 'ALTA',    'tecnico1', 'tecnico2', 'MOT-075',   1.0,  'disparo del térmico del motor auxiliar',          'Sustituido el motor auxiliar.'),
    ('AV-V23', 'CMP-13', 330, '07:00', 120, 'MEDIA',   'tecnico2', 'tecnico3', 'FLT-AIR',   1.0,  'presión insuficiente en la célula 3',             'Limpiado el circuito y cambiado el filtro.'),
    ('AV-V24', 'CMP-13', 200, '06:30', 480, 'CRITICA', 'tecnico3', 'tecnico1', 'MOT-075',   1.0,  'el compresor no arranca y para la célula 3',      'Sustituido el motor de arranque.'),
    ('AV-V25', 'CMP-13', 50,  '10:00', 120, 'MEDIA',   'tecnico1', 'tecnico2', 'FLT-ACE',   1.0,  'consumo de aceite anormal',                       'Cambiado el filtro de aceite y revisados los segmentos.'),
    ('AV-V26', 'CNV-13', 160, '13:30', 60,  'BAJA',    'tecnico2', 'tecnico3', 'GRS-EP2',   0.5,  'ruido en el rodillo de retorno',                  'Engrasado el rodillo.'),
    ('AV-V27', 'CNV-13', 15,  '08:15', 120, 'MEDIA',   'tecnico3', 'tecnico1', 'CRR-CNV',   1.0,  'correa agrietada',                                'Sustituida la correa.'),
    -- Expedición
    ('AV-V28', 'CNV-15', 140, '09:00', 120, 'MEDIA',   'tecnico1', 'tecnico2', 'RD-6204',   2.0,  'la cinta se detiene con palés pesados',           'Cambiados los rodamientos del tambor motriz.'),
    ('AV-V29', 'CMP-14', 90,  '12:30', 60,  'BAJA',    'tecnico2', 'tecnico3', 'FLT-AIR',   1.0,  'fuga de aire en el racor de salida',              'Sustituido el racor y el filtro.'),
    ('AV-V30', 'CNV-17', 40,  '07:30', 180, 'ALTA',    'tecnico3', 'tecnico1', 'CRR-CNV',   1.0,  'la correa se sale del tambor al cargar',          'Sustituida la correa y ajustada la tensión.');

INSERT INTO averia (activo_id, reportada_por_id, descripcion, gravedad, fecha_deteccion, fecha_registro, estado, fecha_resolucion)
SELECT a.id, u.id, v.codigo || ': ' || v.descripcion, v.gravedad,
       (current_date - v.dias) + v.hora,
       (current_date - v.dias) + v.hora + interval '10 minutes',
       'RESUELTA',
       (current_date - v.dias) + v.hora + make_interval(mins => v.minutos)
FROM tmp_averia_v12 v
JOIN activo a ON a.codigo = v.activo
JOIN usuario u ON u.username = v.reporta;

-- Toda avería crítica tiene aviso; los de estas, leídos por el planificador.
INSERT INTO aviso (averia_id, fecha_hora, leido, leido_por_id, fecha_lectura)
SELECT av.id, av.fecha_registro, true, (SELECT id FROM usuario WHERE username = 'planificador'),
       av.fecha_registro + interval '15 minutes'
FROM tmp_averia_v12 v
JOIN averia av ON av.descripcion LIKE v.codigo || ':%'
WHERE v.gravedad = 'CRITICA';

-- Correctiva COMPLETADA (prioridad = gravedad), creada al registrar la avería.
INSERT INTO orden_trabajo (tipo, activo_id, averia_id, descripcion, prioridad, fecha_programada, duracion_estimada_horas,
                           tecnico_id, estado, fecha_creacion)
SELECT 'CORRECTIVA', av.activo_id, av.id, av.descripcion, v.gravedad, av.fecha_deteccion::date, 2.0, u.id, 'COMPLETADA',
       av.fecha_registro
FROM tmp_averia_v12 v
JOIN averia av ON av.descripcion LIKE v.codigo || ':%'
JOIN usuario u ON u.username = v.tecnico;

-- Registro: empieza 20 minutos después de detectarla y termina al resolverla.
INSERT INTO registro_ejecucion (orden_id, tecnico_id, tecnico_nombre, inicio, fin, minutos_empleados, observaciones)
SELECT o.id, u.id, u.nombre_completo, av.fecha_deteccion + interval '20 minutes', av.fecha_resolucion,
       greatest(v.minutos - 30, 10), v.trabajo
FROM tmp_averia_v12 v
JOIN averia av ON av.descripcion LIKE v.codigo || ':%'
JOIN orden_trabajo o ON o.averia_id = av.id
JOIN usuario u ON u.id = o.tecnico_id;

INSERT INTO consumo_repuesto (registro_id, repuesto_id, cantidad)
SELECT r.id, rp.id, v.cantidad
FROM tmp_averia_v12 v
JOIN averia av ON av.descripcion LIKE v.codigo || ':%'
JOIN orden_trabajo o ON o.averia_id = av.id
JOIN registro_ejecucion r ON r.orden_id = o.id
JOIN repuesto rp ON rp.codigo = v.repuesto;

DROP TABLE tmp_averia_v12;
DROP TABLE tmp_prev_v12;
DROP TABLE tmp_plan_v12;
