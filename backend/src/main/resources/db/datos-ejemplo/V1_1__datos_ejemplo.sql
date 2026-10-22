-- =====================================================================================
-- Datos de ejemplo de SI-12 (specs/000-base-comun/data-model.md §4). Solo perfil dev.
-- Datos de PRUEBA: todos los usuarios tienen la contraseña demo1234, que NO es una
-- credencial real. Nombres ficticios.
-- Fechas relativas a CURRENT_DATE (D) para que siempre haya órdenes de hoy, retrasadas e
-- histórico de 12 meses. Sin ids fijos: todo se referencia por clave natural.
-- Para recargar: docker compose down -v && docker compose up --build
-- =====================================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- ---------- 4.1 Usuarios ----------
INSERT INTO usuario (username, nombre_completo, password_hash, rol, activo) VALUES
    ('admin',         'Elena Sanz',   crypt('demo1234', gen_salt('bf', 10)), 'ADMIN_DATOS_MAESTROS',   true),
    ('planificador',  'Pablo Ortega', crypt('demo1234', gen_salt('bf', 10)), 'PLANIFICADOR',           true),
    ('planificador2', 'Irene Molina', crypt('demo1234', gen_salt('bf', 10)), 'PLANIFICADOR',           true),
    ('fiabilidad',    'Jorge Vidal',  crypt('demo1234', gen_salt('bf', 10)), 'RESPONSABLE_FIABILIDAD', true),
    ('tecnico1',      'Ana López',    crypt('demo1234', gen_salt('bf', 10)), 'TECNICO',                true),
    ('tecnico2',      'Bruno Martín', crypt('demo1234', gen_salt('bf', 10)), 'TECNICO',                true),
    ('tecnico3',      'Carla Ruiz',   crypt('demo1234', gen_salt('bf', 10)), 'TECNICO',                true),
    ('tecnico4',      'David Pérez',  crypt('demo1234', gen_salt('bf', 10)), 'TECNICO',                false);

-- ---------- 4.2 Datos maestros ----------
INSERT INTO planta (nombre) VALUES ('Planta Alicante'), ('Planta Elche');

INSERT INTO linea (planta_id, nombre)
SELECT p.id, l.nombre
FROM (VALUES ('Planta Alicante', 'Estampación'), ('Planta Alicante', 'Pintura'),
             ('Planta Elche', 'Montaje'), ('Planta Elche', 'Embalaje')) AS l(planta, nombre)
JOIN planta p ON p.nombre = l.planta;

INSERT INTO tipo_activo (nombre) VALUES ('Prensa hidráulica'), ('Compresor'), ('Cinta transportadora');

INSERT INTO repuesto (codigo, nombre, unidad_medida) VALUES
    ('RD-6204',   'Rodamiento 6204',            'ud'),
    ('FLT-ACE',   'Filtro de aceite',           'ud'),
    ('ACE-HLP46', 'Aceite hidráulico HLP46',    'l'),
    ('JNT-PRN',   'Juego de juntas de prensa',  'ud'),
    ('CRR-CNV',   'Correa de cinta',            'ud'),
    ('FLT-AIR',   'Filtro de aire',             'ud'),
    ('MOT-075',   'Motor 0,75 kW',              'ud'),
    ('GRS-EP2',   'Grasa EP2',                  'kg');

INSERT INTO activo (codigo, nombre, tipo_id, linea_id, ubicacion, estado, horas_uso, fecha_alta, fecha_baja)
SELECT a.codigo, a.nombre, t.id, l.id, a.ubicacion, a.estado, a.horas, a.alta, a.baja
FROM (VALUES
    ('PRN-01', 'Prensa hidráulica 250 t',       'Prensa hidráulica',    'Estampación', 'Nave 1, puesto 3, lado norte', 'OPERATIVO', 1960, current_date - interval '2 years',  NULL::timestamp),
    ('PRN-02', 'Prensa hidráulica 100 t',       'Prensa hidráulica',    'Estampación', 'Nave 1, puesto 7',             'OPERATIVO', 3400, current_date - interval '2 years',  NULL),
    ('CMP-01', 'Compresor de tornillo',         'Compresor',            'Estampación', 'Nave 1, sala de compresores',  'OPERATIVO', 5260, current_date - interval '2 years',  NULL),
    ('CMP-02', 'Compresor de pistón',           'Compresor',            'Pintura',     'Nave 2, exterior este',        'EN_AVERIA', 2170, current_date - interval '2 years',  NULL),
    ('CNV-01', 'Cinta de transporte de piezas', 'Cinta transportadora', 'Pintura',     'Nave 2, puesto 14',            'OPERATIVO', 0,    current_date - interval '2 years',  NULL),
    ('CNV-02', 'Cinta de secado',               'Cinta transportadora', 'Pintura',     'Nave 2, cabina de secado',     'OPERATIVO', 0,    current_date - interval '4 months', NULL),
    ('CNV-03', 'Cinta de montaje',              'Cinta transportadora', 'Montaje',     'Nave A, puesto 2',             'EN_AVERIA', 0,    current_date - interval '2 years',  NULL),
    ('PRN-03', 'Prensa antigua 60 t',           'Prensa hidráulica',    'Montaje',     'Nave A, zona de retirada',     'DE_BAJA',   9800, current_date - interval '2 years',  (current_date - 90)::timestamp)
) AS a(codigo, nombre, tipo, linea, ubicacion, estado, horas, alta, baja)
JOIN tipo_activo t ON t.nombre = a.tipo
JOIN linea l ON l.nombre = a.linea;

INSERT INTO activo_repuesto (activo_id, repuesto_id)
SELECT a.id, r.id
FROM (VALUES
    ('PRN-01', 'RD-6204'), ('PRN-01', 'FLT-ACE'), ('PRN-01', 'ACE-HLP46'), ('PRN-01', 'JNT-PRN'),
    ('PRN-02', 'FLT-ACE'), ('PRN-02', 'ACE-HLP46'),
    ('CMP-01', 'FLT-AIR'), ('CMP-01', 'FLT-ACE'),
    ('CMP-02', 'FLT-AIR'), ('CMP-02', 'MOT-075'),
    ('CNV-01', 'CRR-CNV'), ('CNV-01', 'RD-6204'), ('CNV-01', 'GRS-EP2'),
    ('CNV-02', 'CRR-CNV'), ('CNV-02', 'GRS-EP2'),
    ('CNV-03', 'CRR-CNV'), ('CNV-03', 'MOT-075'),
    ('PRN-03', 'JNT-PRN')
) AS v(activo, repuesto)
JOIN activo a ON a.codigo = v.activo
JOIN repuesto r ON r.codigo = v.repuesto;

-- Una lectura de contador por cada activo con horas > 0 (la de PRN-03, antes de su baja).
INSERT INTO activo_lectura_contador (activo_id, fecha_hora, valor_horas, usuario_id)
SELECT a.id,
       CASE WHEN a.estado = 'DE_BAJA' THEN (current_date - 100) + time '09:00' ELSE (current_date - 1) + time '09:00' END,
       a.horas_uso,
       (SELECT id FROM usuario WHERE username = 'planificador')
FROM activo a
WHERE a.horas_uso > 0;

-- ---------- 4.3 Checklists ----------
INSERT INTO checklist_item (tipo_activo_id, texto, posicion, critico, vigente)
SELECT t.id, c.texto, c.posicion, c.critico, c.vigente
FROM (VALUES
    ('Prensa hidráulica',    'Comprobar nivel de aceite hidráulico', 1, true,  true),
    ('Prensa hidráulica',    'Revisar fugas en latiguillos',         2, true,  true),
    ('Prensa hidráulica',    'Verificar presión de trabajo',         3, false, true),
    ('Prensa hidráulica',    'Limpiar zona de trabajo',              4, false, true),
    ('Prensa hidráulica',    'Revisar manómetro analógico',          5, false, false),
    ('Compresor',            'Purgar condensados',                   1, true,  true),
    ('Compresor',            'Limpiar filtro de aire',               2, false, true),
    ('Compresor',            'Revisar válvula de seguridad',         3, true,  true),
    ('Cinta transportadora', 'Revisar tensión de la correa',         1, true,  true),
    ('Cinta transportadora', 'Engrasar rodamientos',                 2, false, true),
    ('Cinta transportadora', 'Comprobar paradas de emergencia',      3, true,  true)
) AS c(tipo, texto, posicion, critico, vigente)
JOIN tipo_activo t ON t.nombre = c.tipo;

-- ---------- 4.3 Planes ----------
-- PL-9 (PRN-03) no figura en la tabla de §4.3: es el plan del activo ya retirado, necesario
-- para su preventiva histórica (el modelo exige plan en toda preventiva).
INSERT INTO plan_preventivo (activo_id, descripcion, tipo_periodicidad, intervalo, fecha_inicio, horas_referencia,
                             duracion_estimada_horas, prioridad, estado, fecha_ultima_ejecucion, horas_ultima_ejecucion)
SELECT a.id, p.descripcion, p.tipo, p.intervalo, p.inicio, p.referencia, p.duracion, p.prioridad, p.estado,
       p.ultima_fecha, p.ultimas_horas
FROM (VALUES
    -- PL-1: vence en D+3 y no tiene orden → la generará spec-003 (HU-03-CA1).
    ('PRN-01', 'Revisión mensual de la prensa 250 t',      'TIEMPO', 30,   current_date - 90,  NULL::numeric, 2.0, 'ALTA',  'ACTIVO',   current_date - 27,  NULL::numeric),
    -- PL-2: faltan 40 h (2.000 − 1.960) y ya tiene OT-c abierta → no duplica (HU-03-CA3).
    ('PRN-01', 'Cambio de aceite hidráulico cada 2.000 h', 'HORAS',  2000, NULL,               0,             3.0, 'ALTA',  'ACTIVO',   NULL,               NULL),
    -- PL-3: vence en D+20 → no genera (HU-03-CA4).
    ('PRN-02', 'Revisión trimestral de la prensa 100 t',   'TIEMPO', 90,   current_date - 160, NULL,          3.0, 'MEDIA', 'ACTIVO',   current_date - 70,  NULL),
    -- PL-4: faltan 40 h (5.300 − 5.260) y sin orden → genera (HU-03-CA2).
    ('CMP-01', 'Mantenimiento del compresor cada 500 h',   'HORAS',  500,  NULL,               4800,          1.5, 'ALTA',  'ACTIVO',   current_date - 100, 4800),
    -- PL-5: faltan 30 h (2.200 − 2.170) y tiene OT-b retrasada → no duplica.
    ('CMP-02', 'Revisión del compresor cada 1.000 h',      'HORAS',  1000, NULL,               200,           2.0, 'MEDIA', 'ACTIVO',   NULL,               1200),
    -- PL-6: vence hoy y tiene OT-a abierta → no duplica.
    ('CNV-01', 'Engrase semanal de la cinta',              'TIEMPO', 7,    current_date - 60,  NULL,          1.0, 'BAJA',  'ACTIVO',   current_date - 7,   NULL),
    -- PL-7: vence hoy y tiene OT-d en curso.
    ('CNV-02', 'Revisión quincenal de la cinta de secado', 'TIEMPO', 15,   current_date - 105, NULL,          1.0, 'MEDIA', 'ACTIVO',   current_date - 15,  NULL),
    -- PL-8: inactivo → no genera (HU-03-CA4).
    ('CNV-03', 'Revisión mensual de la cinta de montaje',  'TIEMPO', 30,   current_date - 200, NULL,          1.0, 'MEDIA', 'INACTIVO', NULL,               NULL),
    -- PL-9: activo de baja.
    ('PRN-03', 'Revisión mensual de la prensa antigua',    'TIEMPO', 30,   current_date - 400, NULL,          2.0, 'MEDIA', 'INACTIVO', current_date - 120, NULL)
) AS p(activo, descripcion, tipo, intervalo, inicio, referencia, duracion, prioridad, estado, ultima_fecha, ultimas_horas)
JOIN activo a ON a.codigo = p.activo;

-- ---------- 4.4 Averías y avisos ----------
INSERT INTO averia (activo_id, reportada_por_id, descripcion, gravedad, fecha_deteccion, fecha_registro, estado, fecha_resolucion)
SELECT a.id, u.id, v.descripcion, v.gravedad, v.deteccion, v.deteccion + interval '10 minutes', v.estado, v.resolucion
FROM (VALUES
    -- PRN-01: reparaciones de 2 h, 4 h y 6 h → MTTR 4,0 h (spec-008).
    ('PRN-01', 'tecnico1', 'AV-1: fuga de aceite en el cilindro principal',     'MEDIA',   (current_date - 60) + time '10:00',  'RESUELTA', (current_date - 60) + time '12:00'),
    ('PRN-01', 'tecnico2', 'AV-2: ruido anómalo en la bomba hidráulica',        'ALTA',    (current_date - 40) + time '08:00',  'RESUELTA', (current_date - 40) + time '12:00'),
    ('PRN-01', 'tecnico1', 'AV-3: la prensa no alcanza la presión de trabajo',  'CRITICA', (current_date - 20) + time '07:00',  'RESUELTA', (current_date - 20) + time '13:00'),
    ('CNV-01', 'tecnico2', 'AV-4: la cinta patina con carga',                   'BAJA',    (current_date - 150) + time '11:00', 'RESUELTA', (current_date - 150) + time '14:00'),
    ('PRN-03', 'tecnico1', 'AV-7: rotura de junta en la prensa antigua',        'ALTA',    (current_date - 200) + time '09:00', 'RESUELTA', (current_date - 200) + time '14:00'),
    -- Abiertas.
    ('CMP-02', 'tecnico2', 'AV-5: el compresor se detiene por sobretemperatura', 'CRITICA', date_trunc('minute', localtimestamp) - interval '1 hour', 'ABIERTA', NULL::timestamp),
    ('CNV-03', 'tecnico2', 'AV-6: vibración excesiva en el rodillo motriz',     'MEDIA',   (current_date - 1) + time '15:00',   'ABIERTA', NULL)
) AS v(activo, reporta, descripcion, gravedad, deteccion, estado, resolucion)
JOIN activo a ON a.codigo = v.activo
JOIN usuario u ON u.username = v.reporta;

-- Toda avería crítica tiene aviso: AV-3 ya leído, AV-5 sin leer.
INSERT INTO aviso (averia_id, fecha_hora, leido, leido_por_id, fecha_lectura)
SELECT av.id, av.fecha_registro, true, (SELECT id FROM usuario WHERE username = 'planificador'), av.fecha_registro + interval '20 minutes'
FROM averia av WHERE av.descripcion LIKE 'AV-3:%';

INSERT INTO aviso (averia_id, fecha_hora, leido)
SELECT av.id, av.fecha_registro, false
FROM averia av WHERE av.descripcion LIKE 'AV-5:%';

-- ---------- 4.4 Órdenes abiertas (OT-a … OT-f) ----------
-- Cada bloque inserta la orden y, si es preventiva, copia el checklist vigente del tipo.

-- OT-a: preventiva PL-6, CNV-01, BAJA, hoy, tecnico1, PENDIENTE.
WITH o AS (
    INSERT INTO orden_trabajo (tipo, activo_id, plan_id, descripcion, prioridad, fecha_programada, duracion_estimada_horas, tecnico_id, estado, fecha_creacion)
    SELECT 'PREVENTIVA', p.activo_id, p.id, p.descripcion, 'BAJA', current_date, 1.0,
           (SELECT id FROM usuario WHERE username = 'tecnico1'), 'PENDIENTE', (current_date - 1) + time '06:00'
    FROM plan_preventivo p WHERE p.descripcion = 'Engrase semanal de la cinta'
    RETURNING id)
INSERT INTO orden_checklist (orden_id, posicion, texto, critico)
SELECT o.id, ci.posicion, ci.texto, ci.critico
FROM o, checklist_item ci JOIN tipo_activo t ON t.id = ci.tipo_activo_id
WHERE t.nombre = 'Cinta transportadora' AND ci.vigente;

-- OT-b: preventiva PL-5, CMP-02, MEDIA, D−2 (retrasada), tecnico1, PENDIENTE.
WITH o AS (
    INSERT INTO orden_trabajo (tipo, activo_id, plan_id, descripcion, prioridad, fecha_programada, duracion_estimada_horas, tecnico_id, estado, fecha_creacion)
    SELECT 'PREVENTIVA', p.activo_id, p.id, p.descripcion, 'MEDIA', current_date - 2, 2.0,
           (SELECT id FROM usuario WHERE username = 'tecnico1'), 'PENDIENTE', (current_date - 3) + time '06:00'
    FROM plan_preventivo p WHERE p.descripcion = 'Revisión del compresor cada 1.000 h'
    RETURNING id)
INSERT INTO orden_checklist (orden_id, posicion, texto, critico)
SELECT o.id, ci.posicion, ci.texto, ci.critico
FROM o, checklist_item ci JOIN tipo_activo t ON t.id = ci.tipo_activo_id
WHERE t.nombre = 'Compresor' AND ci.vigente;

-- OT-c: preventiva PL-2, PRN-01, ALTA, D+2, tecnico1, PENDIENTE.
WITH o AS (
    INSERT INTO orden_trabajo (tipo, activo_id, plan_id, descripcion, prioridad, fecha_programada, duracion_estimada_horas, tecnico_id, estado, fecha_creacion)
    SELECT 'PREVENTIVA', p.activo_id, p.id, p.descripcion, 'ALTA', current_date + 2, 3.0,
           (SELECT id FROM usuario WHERE username = 'tecnico1'), 'PENDIENTE', (current_date - 1) + time '06:00'
    FROM plan_preventivo p WHERE p.descripcion = 'Cambio de aceite hidráulico cada 2.000 h'
    RETURNING id)
INSERT INTO orden_checklist (orden_id, posicion, texto, critico)
SELECT o.id, ci.posicion, ci.texto, ci.critico
FROM o, checklist_item ci JOIN tipo_activo t ON t.id = ci.tipo_activo_id
WHERE t.nombre = 'Prensa hidráulica' AND ci.vigente;

-- OT-d: preventiva PL-7, CNV-02, MEDIA, hoy, tecnico2, EN_CURSO con un punto hecho y un consumo.
WITH o AS (
    INSERT INTO orden_trabajo (tipo, activo_id, plan_id, descripcion, prioridad, fecha_programada, duracion_estimada_horas, tecnico_id, estado, fecha_creacion)
    SELECT 'PREVENTIVA', p.activo_id, p.id, p.descripcion, 'MEDIA', current_date, 1.0,
           (SELECT id FROM usuario WHERE username = 'tecnico2'), 'EN_CURSO', (current_date - 1) + time '06:00'
    FROM plan_preventivo p WHERE p.descripcion = 'Revisión quincenal de la cinta de secado'
    RETURNING id),
c AS (
    INSERT INTO orden_checklist (orden_id, posicion, texto, critico)
    SELECT o.id, ci.posicion, ci.texto, ci.critico
    FROM o, checklist_item ci JOIN tipo_activo t ON t.id = ci.tipo_activo_id
    WHERE t.nombre = 'Cinta transportadora' AND ci.vigente),
r AS (
    INSERT INTO registro_ejecucion (orden_id, tecnico_id, tecnico_nombre, inicio)
    SELECT o.id, u.id, u.nombre_completo, date_trunc('minute', localtimestamp) - interval '30 minutes'
    FROM o, usuario u WHERE u.username = 'tecnico2'
    RETURNING id),
x AS (
    INSERT INTO ejecucion_resultado_punto (registro_id, posicion, resultado, observacion)
    SELECT r.id, 1, 'HECHO', NULL FROM r)
INSERT INTO consumo_repuesto (registro_id, repuesto_id, cantidad)
SELECT r.id, (SELECT id FROM repuesto WHERE codigo = 'GRS-EP2'), 0.25 FROM r;

-- OT-e: correctiva de AV-5 (crítica), CMP-02, CRITICA, hoy, sin técnico, PENDIENTE.
INSERT INTO orden_trabajo (tipo, activo_id, averia_id, descripcion, prioridad, fecha_programada, duracion_estimada_horas, tecnico_id, estado, fecha_creacion)
SELECT 'CORRECTIVA', av.activo_id, av.id, av.descripcion, 'CRITICA', current_date, 2.0, NULL, 'PENDIENTE', av.fecha_registro
FROM averia av WHERE av.descripcion LIKE 'AV-5:%';

-- OT-f: correctiva de AV-6 (media), CNV-03, MEDIA, D+1, tecnico2, PENDIENTE.
INSERT INTO orden_trabajo (tipo, activo_id, averia_id, descripcion, prioridad, fecha_programada, duracion_estimada_horas, tecnico_id, estado, fecha_creacion)
SELECT 'CORRECTIVA', av.activo_id, av.id, av.descripcion, 'MEDIA', current_date + 1, 2.0,
       (SELECT id FROM usuario WHERE username = 'tecnico2'), 'PENDIENTE', av.fecha_registro
FROM averia av WHERE av.descripcion LIKE 'AV-6:%';

-- ---------- 4.4 Histórico cerrado ----------

-- Correctivas completadas: fin del registro = fecha_resolucion de su avería.
WITH datos (prefijo, tecnico, inicio_min, minutos, repuesto, cantidad, observaciones) AS (VALUES
    ('AV-1:', 'tecnico1', 30,  80,  'JNT-PRN',   1.0, 'Sustituidas las juntas del cilindro principal.'),
    ('AV-2:', 'tecnico2', 45,  180, 'RD-6204',   2.0, 'Cambiados los rodamientos de la bomba.'),
    ('AV-3:', 'tecnico1', 45,  300, 'ACE-HLP46', 5.0, 'Purgado el circuito y repuesto el aceite.'),
    ('AV-4:', 'tecnico2', 20,  150, 'CRR-CNV',   1.0, 'Sustituida la correa desgastada.'),
    ('AV-7:', 'tecnico1', 30,  240, 'JNT-PRN',   1.0, 'Cambiada la junta rota.')),
o AS (
    INSERT INTO orden_trabajo (tipo, activo_id, averia_id, descripcion, prioridad, fecha_programada, duracion_estimada_horas, tecnico_id, estado, fecha_creacion)
    SELECT 'CORRECTIVA', av.activo_id, av.id, av.descripcion, av.gravedad, av.fecha_deteccion::date, 2.0, u.id, 'COMPLETADA', av.fecha_registro
    FROM datos d JOIN averia av ON av.descripcion LIKE d.prefijo || '%' JOIN usuario u ON u.username = d.tecnico
    RETURNING id, averia_id, tecnico_id),
r AS (
    INSERT INTO registro_ejecucion (orden_id, tecnico_id, tecnico_nombre, inicio, fin, minutos_empleados, observaciones)
    SELECT o.id, u.id, u.nombre_completo, av.fecha_deteccion + make_interval(mins => d.inicio_min), av.fecha_resolucion,
           d.minutos, d.observaciones
    FROM o JOIN averia av ON av.id = o.averia_id JOIN usuario u ON u.id = o.tecnico_id
         JOIN datos d ON av.descripcion LIKE d.prefijo || '%'
    RETURNING id, orden_id)
INSERT INTO consumo_repuesto (registro_id, repuesto_id, cantidad)
SELECT r.id, rp.id, d.cantidad
FROM r JOIN o ON o.id = r.orden_id JOIN averia av ON av.id = o.averia_id
     JOIN datos d ON av.descripcion LIKE d.prefijo || '%' JOIN repuesto rp ON rp.codigo = d.repuesto;

-- Preventiva de PL-1 completada en D−57 por tecnico4 (hoy de baja), con el punto ya retirado.
WITH o AS (
    INSERT INTO orden_trabajo (tipo, activo_id, plan_id, descripcion, prioridad, fecha_programada, duracion_estimada_horas, tecnico_id, estado, fecha_creacion)
    SELECT 'PREVENTIVA', p.activo_id, p.id, p.descripcion, 'ALTA', current_date - 57, 2.0,
           (SELECT id FROM usuario WHERE username = 'tecnico4'), 'COMPLETADA', (current_date - 60) + time '06:00'
    FROM plan_preventivo p WHERE p.descripcion = 'Revisión mensual de la prensa 250 t'
    RETURNING id),
c AS (
    INSERT INTO orden_checklist (orden_id, posicion, texto, critico)
    SELECT o.id, ci.posicion, ci.texto, ci.critico
    FROM o, checklist_item ci JOIN tipo_activo t ON t.id = ci.tipo_activo_id
    WHERE t.nombre = 'Prensa hidráulica'),
r AS (
    INSERT INTO registro_ejecucion (orden_id, tecnico_id, tecnico_nombre, inicio, fin, minutos_empleados, observaciones)
    SELECT o.id, u.id, u.nombre_completo, (current_date - 57) + time '09:00', (current_date - 57) + time '11:00', 110,
           'Revisión completa sin incidencias. Cambiado el filtro de aceite.'
    FROM o, usuario u WHERE u.username = 'tecnico4'
    RETURNING id),
x AS (
    INSERT INTO ejecucion_resultado_punto (registro_id, posicion, resultado, observacion)
    SELECT r.id, pos, 'HECHO', NULL FROM r, generate_series(1, 5) AS pos)
INSERT INTO consumo_repuesto (registro_id, repuesto_id, cantidad)
SELECT r.id, rp.id, v.cantidad
FROM r, (VALUES ('ACE-HLP46', 2.0), ('FLT-ACE', 1.0)) AS v(codigo, cantidad) JOIN repuesto rp ON rp.codigo = v.codigo;

-- Preventiva de PL-1 completada en D−27 por tecnico1 (checklist vigente, un punto «no aplica»).
WITH o AS (
    INSERT INTO orden_trabajo (tipo, activo_id, plan_id, descripcion, prioridad, fecha_programada, duracion_estimada_horas, tecnico_id, estado, fecha_creacion)
    SELECT 'PREVENTIVA', p.activo_id, p.id, p.descripcion, 'ALTA', current_date - 27, 2.0,
           (SELECT id FROM usuario WHERE username = 'tecnico1'), 'COMPLETADA', (current_date - 30) + time '06:00'
    FROM plan_preventivo p WHERE p.descripcion = 'Revisión mensual de la prensa 250 t'
    RETURNING id),
c AS (
    INSERT INTO orden_checklist (orden_id, posicion, texto, critico)
    SELECT o.id, ci.posicion, ci.texto, ci.critico
    FROM o, checklist_item ci JOIN tipo_activo t ON t.id = ci.tipo_activo_id
    WHERE t.nombre = 'Prensa hidráulica' AND ci.vigente),
r AS (
    INSERT INTO registro_ejecucion (orden_id, tecnico_id, tecnico_nombre, inicio, fin, minutos_empleados, observaciones)
    SELECT o.id, u.id, u.nombre_completo, (current_date - 27) + time '08:00', (current_date - 27) + time '09:45', 95,
           'Presión de trabajo correcta.'
    FROM o, usuario u WHERE u.username = 'tecnico1'
    RETURNING id),
x AS (
    INSERT INTO ejecucion_resultado_punto (registro_id, posicion, resultado, observacion)
    SELECT r.id, v.pos, v.resultado, v.observacion
    FROM r, (VALUES (1, 'HECHO', NULL), (2, 'HECHO', NULL), (3, 'HECHO', NULL),
                    (4, 'NO_APLICA', 'Zona ya limpiada por el equipo de producción.')) AS v(pos, resultado, observacion))
INSERT INTO consumo_repuesto (registro_id, repuesto_id, cantidad)
SELECT r.id, (SELECT id FROM repuesto WHERE codigo = 'FLT-ACE'), 1.0 FROM r;

-- Preventiva de PL-1 CANCELADA (motivo «Duplicada por error»).
WITH o AS (
    INSERT INTO orden_trabajo (tipo, activo_id, plan_id, descripcion, prioridad, fecha_programada, duracion_estimada_horas, tecnico_id, estado,
                               motivo_cancelacion, fecha_creacion, fecha_cancelacion)
    SELECT 'PREVENTIVA', p.activo_id, p.id, p.descripcion, 'ALTA', current_date - 28, 2.0,
           (SELECT id FROM usuario WHERE username = 'tecnico1'), 'CANCELADA',
           'Duplicada por error', (current_date - 30) + time '06:05', (current_date - 30) + time '10:00'
    FROM plan_preventivo p WHERE p.descripcion = 'Revisión mensual de la prensa 250 t'
    RETURNING id)
INSERT INTO orden_checklist (orden_id, posicion, texto, critico)
SELECT o.id, ci.posicion, ci.texto, ci.critico
FROM o, checklist_item ci JOIN tipo_activo t ON t.id = ci.tipo_activo_id
WHERE t.nombre = 'Prensa hidráulica' AND ci.vigente;

-- Preventiva de PL-4 (CMP-01) completada en D−100 por tecnico2, y de PL-9 (PRN-03) en D−120 por tecnico1.
WITH datos (plan, tipo_activo, tecnico, dias, repuesto, observaciones) AS (VALUES
    ('Mantenimiento del compresor cada 500 h', 'Compresor',         'tecnico2', 100, 'FLT-AIR', 'Filtro de aire sustituido.'),
    ('Revisión mensual de la prensa antigua',  'Prensa hidráulica', 'tecnico1', 120, 'JNT-PRN', 'Última revisión antes de retirar el equipo.')),
o AS (
    INSERT INTO orden_trabajo (tipo, activo_id, plan_id, descripcion, prioridad, fecha_programada, duracion_estimada_horas, tecnico_id, estado, fecha_creacion)
    SELECT 'PREVENTIVA', p.activo_id, p.id, p.descripcion, p.prioridad, current_date - d.dias, p.duracion_estimada_horas, u.id,
           'COMPLETADA', (current_date - d.dias - 3) + time '06:00'
    FROM datos d JOIN plan_preventivo p ON p.descripcion = d.plan JOIN usuario u ON u.username = d.tecnico
    RETURNING id, plan_id),
c AS (
    INSERT INTO orden_checklist (orden_id, posicion, texto, critico)
    SELECT o.id, ci.posicion, ci.texto, ci.critico
    FROM o JOIN plan_preventivo p ON p.id = o.plan_id JOIN datos d ON d.plan = p.descripcion
         JOIN tipo_activo t ON t.nombre = d.tipo_activo JOIN checklist_item ci ON ci.tipo_activo_id = t.id AND ci.vigente),
r AS (
    INSERT INTO registro_ejecucion (orden_id, tecnico_id, tecnico_nombre, inicio, fin, minutos_empleados, observaciones)
    SELECT o.id, u.id, u.nombre_completo, (current_date - d.dias) + time '09:00', (current_date - d.dias) + time '10:30', 85, d.observaciones
    FROM o JOIN plan_preventivo p ON p.id = o.plan_id JOIN datos d ON d.plan = p.descripcion JOIN usuario u ON u.username = d.tecnico
    RETURNING id, orden_id),
x AS (
    INSERT INTO ejecucion_resultado_punto (registro_id, posicion, resultado, observacion)
    SELECT r.id, ci.posicion, 'HECHO', NULL
    FROM r JOIN o ON o.id = r.orden_id JOIN plan_preventivo p ON p.id = o.plan_id
         JOIN datos d ON d.plan = p.descripcion JOIN tipo_activo t ON t.nombre = d.tipo_activo
         JOIN checklist_item ci ON ci.tipo_activo_id = t.id AND ci.vigente)
INSERT INTO consumo_repuesto (registro_id, repuesto_id, cantidad)
SELECT r.id, rp.id, 1.0
FROM r JOIN o ON o.id = r.orden_id JOIN plan_preventivo p ON p.id = o.plan_id
     JOIN datos d ON d.plan = p.descripcion JOIN repuesto rp ON rp.codigo = d.repuesto;
