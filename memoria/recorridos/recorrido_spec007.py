"""Recorrido V1–V21 del quickstart de spec-007 por API (solo biblioteca estándar).

Uso: python recorrido_spec007.py http://localhost:8080
Necesita los datos de ejemplo recién cargados (docker compose down -v && up --build) el mismo
día (las fechas son relativas al día de carga, D = hoy).
Contraseña de PRUEBA de los datos de ejemplo (no es una credencial real): demo1234.
"""
import datetime
import http.cookiejar
import json
import sys
import urllib.error
import urllib.request

BASE = sys.argv[1].rstrip('/')
HOY = datetime.date.today()
resultados = []


class Sesion:
    def __init__(self, usuario=None):
        self.opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
        if usuario:
            estado, _ = self.pet('POST', '/api/auth/login', {'usuario': usuario, 'contrasena': 'demo1234'})
            assert estado == 200, f'login {usuario}: {estado}'

    def pet(self, metodo, ruta, cuerpo=None):
        datos = json.dumps(cuerpo).encode() if cuerpo is not None else None
        req = urllib.request.Request(BASE + ruta, data=datos, method=metodo)
        req.add_header('Accept', 'application/json')
        if datos is not None:
            req.add_header('Content-Type', 'application/json')
        try:
            with self.opener.open(req) as r:
                texto = r.read().decode()
                return r.status, (json.loads(texto) if texto else None)
        except urllib.error.HTTPError as e:
            texto = e.read().decode()
            try:
                return e.code, json.loads(texto) if texto else None
            except ValueError:
                return e.code, None


def paso(nombre, ca):
    def deco(f):
        try:
            detalle = f()
            resultados.append((nombre, ca, True, detalle))
        except Exception as e:  # noqa: BLE001
            resultados.append((nombre, ca, False, f'{type(e).__name__}: {e}'))
        return f
    return deco


def comprobar(cond, texto):
    if not cond:
        raise AssertionError(texto)


def d(dias, hora):
    """Fecha y hora ISO de D−dias a la hora dada (como en los datos de ejemplo)."""
    return f'{HOY - datetime.timedelta(days=dias)}T{hora}:00'


def dia(dias):
    return str(HOY - datetime.timedelta(days=dias))


plan_s = Sesion('planificador')
fia = Sesion('fiabilidad')
tec = Sesion('tecnico1')
admin = Sesion('admin')
anonimo = Sesion()

_, lista = plan_s.pet('GET', '/api/activos?incluirBaja=true')
ACT = {a['codigo']: a for a in (lista or [])} if isinstance(lista, list) else {}
ctx = {}


def historico(codigo, consulta='', sesion=None):
    estado, cuerpo = (sesion or plan_s).pet('GET', f"/api/historico/activos/{ACT[codigo]['id']}{consulta}")
    comprobar(estado == 200, f'GET histórico {codigo}{consulta} → {estado} {cuerpo}')
    return cuerpo


def fechas(cuerpo):
    return [i['fechaIntervencion'] for i in cuerpo['intervenciones']['contenido']]


@paso('V1 buscador con los de baja', 'CA17, SC-001')
def v1():
    estado, cuerpo = plan_s.pet('GET', '/api/activos?texto=PRN&incluirBaja=true')
    comprobar(estado == 200, f'búsqueda → {estado}')
    codigos = {a['codigo']: a['estado'] for a in cuerpo}
    # PRN-11…PRN-15 son de la Planta Valencia (V1_2).
    comprobar(set(codigos) == {'PRN-01', 'PRN-02', 'PRN-03', 'PRN-11', 'PRN-12', 'PRN-13', 'PRN-14', 'PRN-15'},
              f'activos {codigos}')
    comprobar(codigos['PRN-03'] == 'DE_BAJA', 'PRN-03 debería estar DE_BAJA')
    return f'{sorted(codigos)}; PRN-03 DE_BAJA'


@paso('V2 histórico de PRN-01 en orden, con la cancelada y sin OT-c', 'CA1, CA2, CA3')
def v2():
    h = historico('PRN-01')
    comprobar(h['activo']['planta']['nombre'] == 'Planta Alicante' and h['activo']['linea']['nombre'] == 'Estampación',
              f"cabecera {h['activo']}")
    comprobar(h['averiasAbiertas'] == [], 'PRN-01 no tiene averías abiertas')
    esperado = [d(20, '13:00'), d(27, '09:45'), d(30, '10:00'), d(40, '12:00'), d(57, '11:00'), d(60, '12:00')]
    comprobar(fechas(h) == esperado, f'fechas {fechas(h)} ≠ {esperado}')
    c = h['intervenciones']['contenido']
    ctx['prn01'] = c
    comprobar([i['tipo'] for i in c] == ['CORRECTIVA', 'PREVENTIVA', 'PREVENTIVA', 'CORRECTIVA', 'PREVENTIVA', 'CORRECTIVA'],
              'tipos')
    canc = c[2]
    comprobar(canc['estado'] == 'CANCELADA' and canc['motivoCancelacion'] == 'Duplicada por error'
              and canc['minutosEmpleados'] is None and canc['tecnicoNombre'] == 'Ana López', f'cancelada {canc}')
    comprobar(c[0]['tecnicoNombre'] == 'Ana López' and c[0]['minutosEmpleados'] == 300, 'AV-3')
    _, pendientes = plan_s.pet('GET', '/api/ordenes?estado=PENDIENTE&tamano=100')
    otc = [o for o in pendientes['contenido'] if o['activo']['codigo'] == 'PRN-01']
    comprobar(len(otc) == 1, f'OT-c pendiente de PRN-01: {otc}')
    ctx['otc'] = otc[0]['id']
    comprobar(ctx['otc'] not in [i['ordenId'] for i in c], 'OT-c no debe salir')
    return f"6 intervenciones en orden; cancelada 3.ª; OT-c (id {ctx['otc']}) fuera"


@paso('V3 resumen de PRN-01', 'CA11, CA14')
def v3():
    estado, r = plan_s.pet('GET', f"/api/historico/activos/{ACT['PRN-01']['id']}/resumen")
    comprobar(estado == 200, f'resumen → {estado}')
    comprobar(r['numPreventivas'] == 2 and r['numCorrectivas'] == 3, f'conteos {r}')
    comprobar(r['averiasPorGravedad'] == {'BAJA': 0, 'MEDIA': 1, 'ALTA': 1, 'CRITICA': 1}, f"gravedades {r['averiasPorGravedad']}")
    top = [(x['repuesto']['codigo'], float(x['cantidadTotal'])) for x in r['repuestosMasConsumidos']]
    comprobar(top == [('ACE-HLP46', 7.0), ('FLT-ACE', 2.0), ('RD-6204', 2.0)], f'top {top}')
    return f'2 prev., 3 corr.; {top}'


def detalle(orden_id):
    estado, cuerpo = plan_s.pet('GET', f'/api/historico/intervenciones/{orden_id}')
    comprobar(estado == 200, f'detalle {orden_id} → {estado} {cuerpo}')
    return cuerpo


@paso('V5 detalle de la preventiva del D−27', 'CA6')
def v5():
    dt = detalle(ctx['prn01'][1]['ordenId'])
    res = [p['resultado'] for p in dt['puntos']]
    comprobar(res == ['HECHO', 'HECHO', 'HECHO', 'NO_APLICA'], f'resultados {res}')
    comprobar(dt['puntos'][3]['observacion'] == 'Zona ya limpiada por el equipo de producción.', 'observación del punto')
    comprobar([c['repuesto']['codigo'] for c in dt['consumos']] == ['FLT-ACE'], 'consumos')
    comprobar(dt['observaciones'] == 'Presión de trabajo correcta.', 'observaciones')
    comprobar(dt['inicio'] == d(27, '08:00') and dt['fin'] == d(27, '09:45'), f"horas {dt['inicio']} {dt['fin']}")
    return '4 puntos (3 HECHO, 1 NO_APLICA), 1 FLT-ACE, 08:00–09:45'


@paso('V6 preventiva del D−57 con técnico inactivo', 'CA6, casos límite')
def v6():
    dt = detalle(ctx['prn01'][4]['ordenId'])
    comprobar(dt['tecnicoNombre'] == 'David Pérez', f"técnico {dt['tecnicoNombre']}")
    comprobar(len(dt['puntos']) == 5 and all(p['resultado'] == 'HECHO' for p in dt['puntos']), 'puntos')
    return 'David Pérez (inactivo), 5 puntos HECHO'


@paso('V7 correctiva AV-3 con su avería', 'CA7')
def v7():
    dt = detalle(ctx['prn01'][0]['ordenId'])
    av = dt['averia']
    comprobar(av['gravedad'] == 'CRITICA' and av['fechaDeteccion'] == d(20, '07:00')
              and av['fechaResolucion'] == d(20, '13:00'), f'avería {av}')
    return f"{av['descripcion'][:20]}…, CRITICA"


@paso('V8 detalle de la cancelada', 'CA21')
def v8():
    dt = detalle(ctx['prn01'][2]['ordenId'])
    comprobar(dt['estado'] == 'CANCELADA' and dt['puntos'] == [] and dt['consumos'] == []
              and dt['inicio'] is None and dt['motivoCancelacion'] == 'Duplicada por error', f'cancelada {dt}')
    estado, cuerpo = plan_s.pet('GET', f"/api/historico/intervenciones/{ctx['otc']}")
    comprobar(estado == 409, f'detalle de OT-c (pendiente) → {estado}')
    return 'sin puntos ni consumos; OT-c → 409'


@paso('V9 solo correctivas', 'CA8, CA11')
def v9():
    h = historico('PRN-01', '?tipo=CORRECTIVA')
    comprobar(fechas(h) == [d(20, '13:00'), d(40, '12:00'), d(60, '12:00')], f'fechas {fechas(h)}')
    _, r = plan_s.pet('GET', f"/api/historico/activos/{ACT['PRN-01']['id']}/resumen?tipo=CORRECTIVA")
    comprobar(r['numPreventivas'] == 0 and r['numCorrectivas'] == 3, f'resumen {r}')
    return '3 correctivas; resumen 0/3'


@paso('V10 solo preventivas', 'CA8, CA14')
def v10():
    h = historico('PRN-01', '?tipo=PREVENTIVA')
    comprobar(len(fechas(h)) == 3, f'fechas {fechas(h)}')
    _, r = plan_s.pet('GET', f"/api/historico/activos/{ACT['PRN-01']['id']}/resumen?tipo=PREVENTIVA")
    comprobar(set(r['averiasPorGravedad'].values()) == {0}, f"gravedades {r['averiasPorGravedad']}")
    return '3 (2 completadas + cancelada); averías a 0'


@paso('V11 rango D−40 a D−27', 'CA9')
def v11():
    h = historico('PRN-01', f'?desde={dia(40)}&hasta={dia(27)}')
    comprobar(fechas(h) == [d(27, '09:45'), d(30, '10:00'), d(40, '12:00')], f'fechas {fechas(h)}')
    return '3, ambos extremos incluidos'


@paso('V12–V13 rango abierto y de un día', 'CA15')
def v12():
    h = historico('PRN-01', f'?desde={dia(30)}')
    comprobar(fechas(h) == [d(20, '13:00'), d(27, '09:45'), d(30, '10:00')], f'desde {fechas(h)}')
    h = historico('PRN-01', f'?desde={dia(20)}&hasta={dia(20)}')
    comprobar(fechas(h) == [d(20, '13:00')], f'un día {fechas(h)}')
    return 'solo desde → 3; un día → 1'


@paso('V14 rango futuro', 'casos límite')
def v14():
    futuro = str(HOY + datetime.timedelta(days=30))
    h = historico('PRN-01', f'?desde={futuro}')
    comprobar(h['intervenciones']['totalElementos'] == 0, 'debería estar vacío')
    _, r = plan_s.pet('GET', f"/api/historico/activos/{ACT['PRN-01']['id']}/resumen?desde={futuro}")
    comprobar(r['numPreventivas'] == 0 and r['repuestosMasConsumidos'] == [], f'resumen {r}')
    return 'vacío y resumen a 0'


@paso('V15 CNV-02 sin intervenciones', 'CA3, CA4')
def v15():
    h = historico('CNV-02')
    comprobar(h['intervenciones']['totalElementos'] == 0, f"{h['intervenciones']}")
    return 'página vacía (su OT-d está en curso)'


@paso('V16 CMP-02 con avería abierta', 'CA20, FR-002')
def v16():
    h = historico('CMP-02')
    av = h['averiasAbiertas']
    comprobar(len(av) == 1 and av[0]['gravedad'] == 'CRITICA' and av[0]['ordenCorrectiva']['estado'] == 'PENDIENTE',
              f'averías {av}')
    comprobar(h['intervenciones']['totalElementos'] == 0, 'sin intervenciones cerradas')
    return 'AV-5 crítica con orden pendiente; 0 intervenciones'


@paso('V17 PRN-03 de baja', 'CA5')
def v17():
    h = historico('PRN-03')
    comprobar(h['activo']['estado'] == 'DE_BAJA' and h['activo']['fechaBaja'].startswith(dia(90)), f"activo {h['activo']}")
    tipos = [i['tipo'] for i in h['intervenciones']['contenido']]
    comprobar(tipos == ['PREVENTIVA', 'CORRECTIVA'], f'tipos {tipos}')
    detalle(h['intervenciones']['contenido'][0]['ordenId'])
    _, r = plan_s.pet('GET', f"/api/historico/activos/{ACT['PRN-03']['id']}/resumen")
    comprobar(r['numPreventivas'] == 1 and r['numCorrectivas'] == 1, f'resumen {r}')
    return 'DE_BAJA desde D−90; 2 intervenciones; detalle y resumen OK'


@paso('V19 responsable de fiabilidad', 'CA12')
def v19():
    h = historico('PRN-01', sesion=fia)
    comprobar(h['intervenciones']['totalElementos'] == 6, 'mismas 6')
    estado, _ = fia.pet('GET', f"/api/historico/intervenciones/{ctx['prn01'][0]['ordenId']}")
    comprobar(estado == 200, f'detalle → {estado}')
    return '200 en lista y detalle'


@paso('V21 técnico, administrador y sin sesión', 'CA13')
def v21():
    rutas = [f"/api/historico/activos/{ACT['PRN-01']['id']}", f"/api/historico/activos/{ACT['PRN-01']['id']}/resumen",
             f"/api/historico/intervenciones/{ctx['prn01'][0]['ordenId']}"]
    for s, esperado in ((tec, 403), (admin, 403), (anonimo, 401)):
        for ruta in rutas:
            estado, cuerpo = s.pet('GET', ruta)
            comprobar(estado == esperado, f'{ruta} → {estado} (esperado {esperado})')
            if esperado == 403:
                comprobar(cuerpo['codigo'] == 'ACCESO_DENEGADO', f'código {cuerpo}')
    return '403 ACCESO_DENEGADO ×6; 401 ×3'


@paso('§4 errores de entrada y 404', 'CA10, CA16, CA18')
def v22():
    base = f"/api/historico/activos/{ACT['PRN-01']['id']}"
    casos = [('?desde=2026-12-01&hasta=2026-01-01', 'desde'), ('?tipo=OTRA', 'tipo'), ('?desde=01/02/2026', 'desde'),
             ('?tamano=101', 'tamano'), ('?tamano=0', 'tamano')]
    for consulta, campo in casos:
        estado, cuerpo = plan_s.pet('GET', base + consulta)
        comprobar(estado == 400 and campo in (cuerpo.get('campos') or {}), f'{consulta} → {estado} {cuerpo}')
    for ruta in ('/api/historico/activos/999999', '/api/historico/activos/999999/resumen',
                 '/api/historico/intervenciones/999999'):
        estado, _ = plan_s.pet('GET', ruta)
        comprobar(estado == 404, f'{ruta} → {estado}')
    return '5 × 400 con campos; 3 × 404'


aciertos = sum(1 for r in resultados if r[2])
for nombre, ca, ok, det in resultados:
    print(f"{'OK ' if ok else 'MAL'} | {nombre} | {ca} | {det}")
print(f'\n{aciertos}/{len(resultados)} pasos correctos')
sys.exit(0 if aciertos == len(resultados) else 1)
