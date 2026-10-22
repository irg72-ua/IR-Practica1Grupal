-- =====================================================================================
-- V1: esquema base común de SI-12 (specs/000-base-comun/data-model.md).
-- 13 entidades + 4 tablas de colecciones (activo_repuesto, activo_lectura_contador,
-- orden_checklist, ejecucion_resultado_punto).
-- NO EDITAR tras subir a main: cualquier cambio va en una migración nueva V2__…, V3__…
-- acordada por ambos integrantes (principio VIII). Sin ON DELETE CASCADE: nunca se borra
-- en cascada información con historial (research R11).
-- =====================================================================================

-- ---------- Módulo usuarios ----------
CREATE TABLE usuario (
    id                      bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username                varchar(50)   NOT NULL UNIQUE,
    nombre_completo         varchar(120)  NOT NULL,
    password_hash           varchar(100)  NOT NULL,
    rol                     varchar(30)   NOT NULL
        CHECK (rol IN ('TECNICO', 'PLANIFICADOR', 'RESPONSABLE_FIABILIDAD', 'ADMIN_DATOS_MAESTROS')),
    capacidad_semanal_horas numeric(10,2) NOT NULL DEFAULT 40 CHECK (capacidad_semanal_horas >= 0),
    activo                  boolean       NOT NULL DEFAULT true,
    CHECK (username = lower(username))
);

-- ---------- Módulo activos ----------
CREATE TABLE planta (
    id     bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre varchar(100) NOT NULL UNIQUE
);

CREATE TABLE linea (
    id        bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    planta_id bigint       NOT NULL REFERENCES planta (id),
    nombre    varchar(100) NOT NULL,
    UNIQUE (planta_id, nombre)
);

CREATE TABLE tipo_activo (
    id     bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre varchar(100) NOT NULL UNIQUE
);

CREATE TABLE repuesto (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo        varchar(30)  NOT NULL UNIQUE,
    nombre        varchar(120) NOT NULL,
    unidad_medida varchar(20)  NOT NULL
);

CREATE TABLE activo (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo     varchar(30)   NOT NULL UNIQUE,
    nombre     varchar(120)  NOT NULL,
    tipo_id    bigint        NOT NULL REFERENCES tipo_activo (id),
    linea_id   bigint        NOT NULL REFERENCES linea (id),
    ubicacion  varchar(255)  NOT NULL,
    estado     varchar(20)   NOT NULL CHECK (estado IN ('OPERATIVO', 'EN_AVERIA', 'DE_BAJA')),
    horas_uso  numeric(10,2) NOT NULL DEFAULT 0 CHECK (horas_uso >= 0),
    fecha_alta timestamp(6)  NOT NULL,
    fecha_baja timestamp(6),
    CHECK ((estado = 'DE_BAJA') = (fecha_baja IS NOT NULL))
);

CREATE TABLE activo_repuesto (
    activo_id   bigint NOT NULL REFERENCES activo (id),
    repuesto_id bigint NOT NULL REFERENCES repuesto (id),
    PRIMARY KEY (activo_id, repuesto_id)
);

CREATE TABLE activo_lectura_contador (
    activo_id   bigint        NOT NULL REFERENCES activo (id),
    fecha_hora  timestamp(6)  NOT NULL,
    valor_horas numeric(10,2) NOT NULL CHECK (valor_horas >= 0),
    usuario_id  bigint        NOT NULL REFERENCES usuario (id)
);

-- ---------- Módulo planes ----------
CREATE TABLE checklist_item (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tipo_activo_id bigint       NOT NULL REFERENCES tipo_activo (id),
    texto          varchar(255) NOT NULL,
    posicion       integer      NOT NULL CHECK (posicion >= 1),
    critico        boolean      NOT NULL,
    vigente        boolean      NOT NULL DEFAULT true
);

CREATE TABLE plan_preventivo (
    id                      bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    activo_id               bigint        NOT NULL REFERENCES activo (id),
    descripcion             varchar(255)  NOT NULL,
    tipo_periodicidad       varchar(10)   NOT NULL CHECK (tipo_periodicidad IN ('TIEMPO', 'HORAS')),
    intervalo               integer       NOT NULL CHECK (intervalo > 0),
    fecha_inicio            date,
    horas_referencia        numeric(10,2),
    duracion_estimada_horas numeric(10,2) NOT NULL CHECK (duracion_estimada_horas > 0),
    prioridad               varchar(10)   NOT NULL CHECK (prioridad IN ('ALTA', 'MEDIA', 'BAJA')),
    estado                  varchar(10)   NOT NULL CHECK (estado IN ('ACTIVO', 'INACTIVO')),
    fecha_ultima_ejecucion  date,
    horas_ultima_ejecucion  numeric(10,2),
    CHECK ((tipo_periodicidad = 'TIEMPO' AND fecha_inicio IS NOT NULL AND horas_referencia IS NULL)
        OR (tipo_periodicidad = 'HORAS' AND horas_referencia IS NOT NULL AND fecha_inicio IS NULL))
);

-- ---------- Módulo averias ----------
CREATE TABLE averia (
    id               bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    activo_id        bigint        NOT NULL REFERENCES activo (id),
    reportada_por_id bigint        NOT NULL REFERENCES usuario (id),
    descripcion      varchar(1000) NOT NULL,
    gravedad         varchar(10)   NOT NULL CHECK (gravedad IN ('BAJA', 'MEDIA', 'ALTA', 'CRITICA')),
    fecha_deteccion  timestamp(6)  NOT NULL,
    fecha_registro   timestamp(6)  NOT NULL,
    estado           varchar(10)   NOT NULL CHECK (estado IN ('ABIERTA', 'RESUELTA')),
    fecha_resolucion timestamp(6),
    version          bigint        NOT NULL DEFAULT 0,
    CHECK ((estado = 'RESUELTA') = (fecha_resolucion IS NOT NULL))
);

CREATE TABLE aviso (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    averia_id     bigint       NOT NULL UNIQUE REFERENCES averia (id),
    fecha_hora    timestamp(6) NOT NULL,
    leido         boolean      NOT NULL DEFAULT false,
    leido_por_id  bigint       REFERENCES usuario (id),
    fecha_lectura timestamp(6),
    version       bigint       NOT NULL DEFAULT 0
);

-- ---------- Módulo ordenes ----------
CREATE TABLE orden_trabajo (
    id                      bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tipo                    varchar(12)   NOT NULL CHECK (tipo IN ('PREVENTIVA', 'CORRECTIVA')),
    activo_id               bigint        NOT NULL REFERENCES activo (id),
    plan_id                 bigint        REFERENCES plan_preventivo (id),
    averia_id               bigint        UNIQUE REFERENCES averia (id),
    descripcion             varchar(255)  NOT NULL,
    prioridad               varchar(10)   NOT NULL CHECK (prioridad IN ('CRITICA', 'ALTA', 'MEDIA', 'BAJA')),
    fecha_programada        date          NOT NULL,
    duracion_estimada_horas numeric(10,2) NOT NULL CHECK (duracion_estimada_horas > 0),
    tecnico_id              bigint        REFERENCES usuario (id),
    estado                  varchar(12)   NOT NULL
        CHECK (estado IN ('PENDIENTE', 'EN_CURSO', 'COMPLETADA', 'CANCELADA')),
    motivo_cancelacion      varchar(255),
    fecha_creacion          timestamp(6)  NOT NULL,
    fecha_cancelacion       timestamp(6),
    version                 bigint        NOT NULL DEFAULT 0,
    -- Preventiva ⇔ plan; correctiva ⇔ avería.
    CHECK ((tipo = 'PREVENTIVA' AND plan_id IS NOT NULL AND averia_id IS NULL)
        OR (tipo = 'CORRECTIVA' AND averia_id IS NOT NULL AND plan_id IS NULL)),
    CHECK (estado <> 'CANCELADA' OR (motivo_cancelacion IS NOT NULL AND fecha_cancelacion IS NOT NULL))
);

-- Como máximo una orden abierta por plan (HU-03-CA3, research R11).
CREATE UNIQUE INDEX ux_orden_plan_abierta ON orden_trabajo (plan_id)
    WHERE estado IN ('PENDIENTE', 'EN_CURSO');

CREATE TABLE orden_checklist (
    orden_id bigint       NOT NULL REFERENCES orden_trabajo (id),
    posicion integer      NOT NULL CHECK (posicion >= 1),
    texto    varchar(255) NOT NULL,
    critico  boolean      NOT NULL,
    PRIMARY KEY (orden_id, posicion)
);

-- ---------- Módulo ejecucion ----------
CREATE TABLE registro_ejecucion (
    id                bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    orden_id          bigint        NOT NULL UNIQUE REFERENCES orden_trabajo (id),
    tecnico_id        bigint        NOT NULL REFERENCES usuario (id),
    tecnico_nombre    varchar(120)  NOT NULL,
    inicio            timestamp(6)  NOT NULL,
    fin               timestamp(6),
    minutos_empleados integer       CHECK (minutos_empleados > 0),
    observaciones     varchar(1000)
);

CREATE TABLE ejecucion_resultado_punto (
    registro_id bigint       NOT NULL REFERENCES registro_ejecucion (id),
    posicion    integer      NOT NULL,
    resultado   varchar(10)  NOT NULL CHECK (resultado IN ('HECHO', 'NO_APLICA')),
    observacion varchar(500),
    PRIMARY KEY (registro_id, posicion),
    CHECK (resultado <> 'NO_APLICA' OR observacion IS NOT NULL)
);

CREATE TABLE consumo_repuesto (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    registro_id bigint        NOT NULL REFERENCES registro_ejecucion (id),
    repuesto_id bigint        NOT NULL REFERENCES repuesto (id),
    cantidad    numeric(10,2) NOT NULL CHECK (cantidad > 0)
);

-- ---------- Índices en claves foráneas y consultas frecuentes ----------
CREATE INDEX ix_linea_planta              ON linea (planta_id);
CREATE INDEX ix_activo_tipo               ON activo (tipo_id);
CREATE INDEX ix_activo_linea              ON activo (linea_id);
CREATE INDEX ix_activo_repuesto_repuesto  ON activo_repuesto (repuesto_id);
CREATE INDEX ix_lectura_activo            ON activo_lectura_contador (activo_id);
CREATE INDEX ix_lectura_usuario           ON activo_lectura_contador (usuario_id);
CREATE INDEX ix_checklist_tipo            ON checklist_item (tipo_activo_id);
CREATE INDEX ix_plan_activo               ON plan_preventivo (activo_id);
CREATE INDEX ix_averia_activo             ON averia (activo_id);
CREATE INDEX ix_averia_reportada_por      ON averia (reportada_por_id);
CREATE INDEX ix_averia_fecha_deteccion    ON averia (fecha_deteccion);
CREATE INDEX ix_aviso_leido_por           ON aviso (leido_por_id);
CREATE INDEX ix_orden_activo              ON orden_trabajo (activo_id);
CREATE INDEX ix_orden_plan                ON orden_trabajo (plan_id);
CREATE INDEX ix_orden_tecnico             ON orden_trabajo (tecnico_id);
CREATE INDEX ix_orden_fecha_programada    ON orden_trabajo (fecha_programada);
CREATE INDEX ix_registro_tecnico          ON registro_ejecucion (tecnico_id);
CREATE INDEX ix_consumo_registro          ON consumo_repuesto (registro_id);
CREATE INDEX ix_consumo_repuesto          ON consumo_repuesto (repuesto_id);
