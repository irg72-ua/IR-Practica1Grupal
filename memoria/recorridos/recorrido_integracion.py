"""Verificación integrada del enunciado por API: recorridos que cruzan historias de Izan y Francisco.

Recorrido A (correcto): 003 genera la OT → 004 el técnico la ve → 005 la ejecuta y la cierra →
006 reporta una avería crítica (aviso urgente y correctiva) → 003 el planificador asigna la
correctiva → 005 el técnico la cierra (R2: resuelve la avería) → 007 histórico → 008 indicadores.

Recorrido B (errores, permisos y estado): 403 por rol en 004/006/007/008, 401 sin sesión, 400 de
entrada, 409 por estado (orden no cerrada en 007, orden ya cerrada en 005) y la cadena del
activo de baja (001 → 003/005/006: no se inicia, no se reajusta, no se reporta; sí se cancela).

Uso: python -X utf8 recorrido_integracion.py http://localhost:8080
Necesita los datos de ejemplo recién cargados (docker compose down -v && up --build).
Contraseña de PRUEBA de los datos de ejemplo (no es una credencial real): demo1234.
"""
import http.cookiejar
import json
import sys
import urllib.error
import urllib.request

BASE = sys.argv[1].rstrip('/')
resultados = []


class Sesion:
    def __init__(self, usuario=None):
        self.usuario = usuario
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


def paso(recorrido, nombre, historias):
    def deco(f):
        try:
            detalle = f()
            resultados.append((recorrido, nombre, historias, True, detalle))
        except Exception as e:  # noqa: BLE001
            resultados.append((recorrido, nombre, historias, False, f'{type(e).__name__}: {e}'))
        return f
    return deco


def comprobar(cond, texto):
    if not cond:
        raise AssertionError(texto)


def espera(estado_real, esperado, cuerpo=None):
    comprobar(estado_real == esperado, f'HTTP {estado_real} (se esperaba {esperado}) {json.dumps(cuerpo, ensure_ascii=False)[:300]}')


plan = Sesion('planificador')
fia = Sesion('fiabilidad')
admin = Sesion('admin')
anonimo = Sesion()
tecnicos = {u: Sesion(u) for u in ('tecnico1', 'tecnico2', 'tecnico3')}
ctx = {}


def tec_de(orden):
    nombre = (orden.get('tecnico') or {}).get('nombreCompleto')
    for u, s in tecnicos.items():
        _, yo = s.pet('GET', '/api/auth/yo')
        if yo and (yo.get('id') == (orden.get('tecnico') or {}).get('id')):
            return u, s
    raise AssertionError(f'técnico de la orden no encontrado: {nombre}')


def ejecutar_y_cerrar(sesion, orden_id, minutos):
    estado, ej = sesion.pet('POST', f'/api/ejecuciones/{orden_id}/inicio')
    espera(estado, 201, ej)
    comprobar(ej['estadoOrden'] == 'EN_CURSO', f'estado tras iniciar: {ej["estadoOrden"]}')
    for p in ej.get('puntos') or []:
        estado, cuerpo = sesion.pet('PUT', f'/api/ejecuciones/{orden_id}/puntos/{p["posicion"]}', {'resultado': 'HECHO'})
        espera(estado, 200, cuerpo)
    estado, ej = sesion.pet('POST', f'/api/ejecuciones/{orden_id}/cierre',
                            {'minutosEmpleados': minutos, 'observaciones': 'Recorrido integrado', 'confirmarExceso': True})
    espera(estado, 200, ej)
    comprobar(ej['estadoOrden'] == 'COMPLETADA', f'estado tras cerrar: {ej["estadoOrden"]}')
    return ej


def fila_indicador(activo_id):
    estado, cuerpo = fia.pet('GET', f'/api/indicadores/activos?lineaId={ctx["lineaId"]}')
    espera(estado, 200, cuerpo)
    filas = [f for f in cuerpo['filas'] if f['activo']['id'] == activo_id]
    comprobar(len(filas) == 1, f'filas del activo {activo_id}: {len(filas)}')
    return filas[0]


# ============================================================== Recorrido A (correcto)

@paso('A', 'A1 El planificador genera las OT preventivas y alguna queda asignada a un técnico', 'HU-03')
def _():
    estado, cuerpo = plan.pet('POST', '/api/ordenes/generacion')
    espera(estado, 200, cuerpo)
    creadas = [o for o in cuerpo['ordenesCreadas'] if o.get('tecnico') and not o.get('activoDeBaja')]
    if not creadas:  # si los datos de ejemplo ya traían la orden abierta, se usa una pendiente
        _, pag = plan.pet('GET', '/api/ordenes?estado=PENDIENTE&tamano=100')
        creadas = [o for o in pag['contenido'] if o['tipo'] == 'PREVENTIVA' and o.get('tecnico') and not o.get('activoDeBaja')]
    comprobar(creadas, 'no hay ninguna preventiva pendiente con técnico')
    ctx['todas'] = creadas
    orden = creadas[0]
    ctx['orden'] = orden
    ctx['activoId'] = orden['activo']['id']
    ctx['usuario'], ctx['tec'] = tec_de(orden)
    return f'{len(cuerpo["ordenesCreadas"])} creadas; se sigue la OT {orden["id"]} ({orden["activo"]["codigo"]}) de {ctx["usuario"]}'


@paso('A', 'A2 El técnico ve la OT en «Mis órdenes» con prioridad y ubicación', 'HU-04 (con HU-03)')
def _():
    estado, pag = ctx['tec'].pet('GET', '/api/mis-ordenes?filtro=TODAS&tamano=100')
    espera(estado, 200, pag)
    ids = [o['id'] for o in pag['contenido']]
    comprobar(ctx['orden']['id'] in ids, f'la OT {ctx["orden"]["id"]} no está en {ids}')
    estado, det = ctx['tec'].pet('GET', f'/api/mis-ordenes/{ctx["orden"]["id"]}')
    espera(estado, 200, det)
    texto = json.dumps(det, ensure_ascii=False)
    comprobar('ubicacion' in texto, 'el detalle no trae ubicación')
    return f'{len(ids)} órdenes en su lista; detalle 200 con ubicación'


@paso('A', 'A3 Antes del fallo: indicadores del activo (línea completa)', 'HU-08')
def _():
    _, act = plan.pet('GET', f'/api/activos/{ctx["activoId"]}')
    ctx['lineaId'] = act['linea']['id'] if isinstance(act.get('linea'), dict) else act['lineaId']
    fila = fila_indicador(ctx['activoId'])
    ctx['antes'] = fila
    return f'fallos={fila["fallos"]}, abiertas={fila["averiasAbiertas"]}, MTBF={fila["mtbfTexto"]}, MTTR={fila["mttrTexto"]}'


@paso('A', 'A4 El técnico ejecuta la OT preventiva (inicio, checklist y cierre)', 'HU-05 (con HU-02/03)')
def _():
    ej = ejecutar_y_cerrar(ctx['tec'], ctx['orden']['id'], 45)
    return f'COMPLETADA, {len(ej.get("puntos") or [])} puntos HECHO, {ej["minutosEmpleados"]} min'


@paso('A', 'A5 El técnico reporta una avería CRÍTICA del mismo activo: correctiva y activo EN_AVERIA', 'HU-06 (con HU-01/03)')
def _():
    estado, rep = ctx['tec'].pet('POST', '/api/averias', {
        'activoId': ctx['activoId'], 'descripcion': 'Rotura del eje (recorrido integrado)', 'gravedad': 'CRITICA'})
    espera(estado, 201, rep)
    comprobar(rep['estado'] == 'ABIERTA', f'estado avería {rep["estado"]}')
    comprobar(rep.get('ordenCorrectiva') and rep['ordenCorrectiva'].get('id'), 'sin orden correctiva')
    ctx['averia'] = rep
    ctx['correctivaId'] = rep['ordenCorrectiva']['id']
    _, act = plan.pet('GET', f'/api/activos/{ctx["activoId"]}')
    comprobar(act['estado'] == 'EN_AVERIA', f'activo {act["estado"]}')
    return f'avería {rep["id"]} ABIERTA, correctiva {ctx["correctivaId"]}, activo EN_AVERIA'


@paso('A', 'A6 El planificador recibe el aviso urgente y lo marca leído', 'HU-06')
def _():
    _, tot = plan.pet('GET', '/api/avisos/no-leidos/total')
    comprobar(tot['total'] >= 1, f'total no leídos {tot}')
    _, lista = plan.pet('GET', '/api/avisos?soloNoLeidos=true')
    avisos = [a for a in lista if a['averia']['id'] == ctx['averia']['id']]
    comprobar(len(avisos) == 1, f'avisos de la avería: {len(avisos)}')
    comprobar(avisos[0]['ordenCorrectivaId'] == ctx['correctivaId'], 'el aviso no enlaza la correctiva')
    estado, leido = plan.pet('POST', f'/api/avisos/{avisos[0]["id"]}/lectura')
    espera(estado, 200, leido)
    comprobar(leido['leido'], 'no queda leído')
    return f'aviso {avisos[0]["id"]} (no leídos antes: {tot["total"]}) → leído'


@paso('A', 'A7 La correctiva sale en la gestión de órdenes con prioridad CRÍTICA y el planificador la asigna', 'HU-03 (con HU-06)')
def _():
    estado, det = plan.pet('GET', f'/api/ordenes/{ctx["correctivaId"]}')
    espera(estado, 200, det)
    comprobar(det['tipo'] == 'CORRECTIVA' and det['prioridad'] == 'CRITICA', f'{det["tipo"]} {det["prioridad"]}')
    tecnico_id = ctx['orden']['tecnico']['id']
    estado, r = plan.pet('PATCH', f'/api/ordenes/{ctx["correctivaId"]}', {'tecnicoId': tecnico_id})
    espera(estado, 200, r)
    return f'CORRECTIVA/CRITICA asignada a {ctx["usuario"]}'


@paso('A', 'A8 El técnico ve la correctiva la primera de su lista (prioridad)', 'HU-04 (con HU-06)')
def _():
    _, pag = ctx['tec'].pet('GET', '/api/mis-ordenes?filtro=TODAS&tamano=100')
    comprobar(pag['contenido'] and pag['contenido'][0]['id'] == ctx['correctivaId'],
              f'primera: {pag["contenido"][0]["id"] if pag["contenido"] else None}')
    return 'primera de la lista'


@paso('A', 'A9 El técnico cierra la correctiva: avería RESUELTA y activo OPERATIVO (R2)', 'HU-05 + HU-06')
def _():
    ej = ejecutar_y_cerrar(ctx['tec'], ctx['correctivaId'], 90)
    ctx['finCorrectiva'] = ej['fin']
    _, av = ctx['tec'].pet('GET', f'/api/averias/{ctx["averia"]["id"]}')
    comprobar(av['estado'] == 'RESUELTA', f'avería {av["estado"]}')
    # la respuesta del cierre trae `fin` en nanosegundos; PostgreSQL guarda microsegundos: se compara lo guardado
    _, guardado = ctx['tec'].pet('GET', f'/api/ejecuciones/{ctx["correctivaId"]}')
    comprobar(av['fechaResolucion'] == guardado['fin'], f'fechaResolucion {av["fechaResolucion"]} ≠ fin guardado {guardado["fin"]}')
    _, act = plan.pet('GET', f'/api/activos/{ctx["activoId"]}')
    comprobar(act['estado'] == 'OPERATIVO', f'activo {act["estado"]}')
    return f'cierre 200; avería RESUELTA (fechaResolucion = fin guardado = {guardado["fin"]}); activo OPERATIVO'


@paso('A', 'A10 El histórico del activo muestra las dos intervenciones y la avería ya no está abierta', 'HU-07 (con HU-05/06)')
def _():
    estado, h = plan.pet('GET', f'/api/historico/activos/{ctx["activoId"]}?tamano=100')
    espera(estado, 200, h)
    ids = [i['id'] if 'id' in i else i.get('ordenId') for i in h['intervenciones']['contenido']]
    comprobar(ctx['orden']['id'] in ids and ctx['correctivaId'] in ids, f'intervenciones {ids}')
    abiertas = [a['id'] for a in h['averiasAbiertas']]
    comprobar(ctx['averia']['id'] not in abiertas, 'la avería sigue en averiasAbiertas')
    estado, res = plan.pet('GET', f'/api/historico/activos/{ctx["activoId"]}/resumen')
    espera(estado, 200, res)
    comprobar(res['numPreventivas'] >= 1 and res['numCorrectivas'] >= 1 and res['averiasPorGravedad']['CRITICA'] >= 1, json.dumps(res))
    estado, det = plan.pet('GET', f'/api/historico/intervenciones/{ctx["correctivaId"]}')
    espera(estado, 200, det)
    texto = json.dumps(det, ensure_ascii=False)
    comprobar('Rotura del eje' in texto and '90' in texto, 'el detalle no trae la avería o los minutos')
    return f'{len(ids)} intervenciones; resumen {res["numPreventivas"]} prev./{res["numCorrectivas"]} corr., CRITICA={res["averiasPorGravedad"]["CRITICA"]}; detalle 200'


@paso('A', 'A11 Los indicadores cuentan el fallo nuevo y su tiempo de reparación', 'HU-08 (con HU-06/05)')
def _():
    fila = fila_indicador(ctx['activoId'])
    antes = ctx['antes']
    comprobar(fila['fallos'] == antes['fallos'] + 1, f'fallos {antes["fallos"]} → {fila["fallos"]}')
    comprobar(fila['averiasAbiertas'] == antes['averiasAbiertas'], f'abiertas {antes["averiasAbiertas"]} → {fila["averiasAbiertas"]}')
    comprobar(fila['mttrHoras'] is not None and fila['mtbfHoras'] is not None, f'MTBF {fila["mtbfHoras"]} MTTR {fila["mttrHoras"]}')
    estado, lin = fia.pet('GET', '/api/indicadores/lineas')
    espera(estado, 200, lin)
    comprobar(any(l['linea']['id'] == ctx['lineaId'] for l in lin['filas']), 'la línea no sale en /lineas')
    estado, _ = plan.pet('GET', '/api/indicadores/activos')
    espera(estado, 200)
    return (f'fallos {antes["fallos"]} → {fila["fallos"]}, abiertas {antes["averiasAbiertas"]} → {fila["averiasAbiertas"]}, '
            f'MTBF {antes["mtbfTexto"]} → {fila["mtbfTexto"]}, MTTR {antes["mttrTexto"]} → {fila["mttrTexto"]}; /lineas 200; planificador 200')


# ============================================================== Recorrido B (errores, permisos, estado)

@paso('B', 'B1 Sin sesión: 401 en averías, histórico e indicadores', 'HU-06/07/08')
def _():
    r = [anonimo.pet('GET', u)[0] for u in ('/api/averias/mias', f'/api/historico/activos/{ctx["activoId"]}', '/api/indicadores/activos')]
    comprobar(r == [401, 401, 401], f'{r}')
    return f'{r}'


@paso('B', 'B2 El técnico no ve avisos, histórico ni indicadores (403)', 'HU-06/07/08')
def _():
    t = ctx['tec']
    r = [t.pet('GET', u)[0] for u in ('/api/avisos', '/api/avisos/no-leidos/total', f'/api/historico/activos/{ctx["activoId"]}',
                                      f'/api/historico/intervenciones/{ctx["correctivaId"]}', '/api/indicadores/activos', '/api/indicadores/lineas')]
    comprobar(r == [403] * 6, f'{r}')
    return f'{r}'


@paso('B', 'B3 Responsable de fiabilidad y administrador no reportan averías ni ven «Mis órdenes» (403)', 'HU-04/06')
def _():
    cuerpo = {'activoId': ctx['activoId'], 'descripcion': 'x', 'gravedad': 'BAJA'}
    r = [fia.pet('POST', '/api/averias', cuerpo)[0], admin.pet('POST', '/api/averias', cuerpo)[0],
         fia.pet('GET', '/api/mis-ordenes')[0], admin.pet('GET', '/api/indicadores/activos')[0]]
    comprobar(r == [403, 403, 403, 403], f'{r}')
    return f'{r}'


@paso('B', 'B4 Otro técnico no ve la OT ni la avería ajenas ni puede iniciar su orden (403)', 'HU-04/05/06')
def _():
    otro_u = next(u for u in tecnicos if u != ctx['usuario'])
    otro = tecnicos[otro_u]
    pendiente = next((o for o in ctx['todas'][1:] if o['tecnico']['id'] == ctx['orden']['tecnico']['id']), None)
    r = [otro.pet('GET', f'/api/mis-ordenes/{ctx["orden"]["id"]}')[0],
         otro.pet('GET', f'/api/averias/{ctx["averia"]["id"]}')[0]]
    if pendiente:
        r.append(otro.pet('POST', f'/api/ejecuciones/{pendiente["id"]}/inicio')[0])
    comprobar(all(x == 403 for x in r), f'{r}')
    return f'{otro_u}: {r}'


@paso('B', 'B5 Entradas inválidas: 400 (avería sin datos o futura, periodo invertido, filtro del histórico)', 'HU-06/07/08')
def _():
    t = ctx['tec']
    r = [t.pet('POST', '/api/averias', {'activoId': ctx['activoId'], 'descripcion': '', 'gravedad': 'CRITICA'})[0],
         t.pet('POST', '/api/averias', {'activoId': ctx['activoId'], 'descripcion': 'x', 'gravedad': 'ALTA',
                                        'fechaDeteccion': '2999-01-01T10:00:00'})[0],
         fia.pet('GET', '/api/indicadores/activos?desde=2026-10-10&hasta=2026-01-01')[0],
         fia.pet('GET', '/api/indicadores/activos?desde=13-11-2026')[0],
         plan.pet('GET', f'/api/historico/activos/{ctx["activoId"]}?tipo=OTRA')[0]]
    comprobar(r == [400] * 5, f'{r}')
    return f'{r}'


@paso('B', 'B6 Estado: una orden cerrada no se vuelve a cerrar ni a iniciar (409) y la avería resuelta no reabre', 'HU-05/06')
def _():
    t = ctx['tec']
    r = [t.pet('POST', f'/api/ejecuciones/{ctx["correctivaId"]}/cierre', {'minutosEmpleados': 10})[0],
         t.pet('POST', f'/api/ejecuciones/{ctx["correctivaId"]}/inicio')[0],
         plan.pet('PATCH', f'/api/ordenes/{ctx["correctivaId"]}', {'duracionEstimadaHoras': 3})[0]]
    comprobar(r == [409, 409, 409], f'{r}')
    _, av = t.pet('GET', f'/api/averias/{ctx["averia"]["id"]}')
    comprobar(av['estado'] == 'RESUELTA', av['estado'])
    return f'{r}; avería sigue RESUELTA'


@paso('B', 'B7 Estado: el detalle de histórico de una orden no cerrada da 409', 'HU-07 (con HU-03)')
def _():
    _, pag = plan.pet('GET', '/api/ordenes?estado=PENDIENTE&tamano=100')
    pendiente = pag['contenido'][0]
    estado, cuerpo = plan.pet('GET', f'/api/historico/intervenciones/{pendiente["id"]}')
    espera(estado, 409, cuerpo)
    ctx['pendienteBaja'] = next((o for o in pag['contenido'] if o['activo']['id'] != ctx['activoId'] and o.get('tecnico')
                                 and o['tipo'] == 'PREVENTIVA'), None)
    return f'OT {pendiente["id"]} PENDIENTE → 409'


@paso('B', 'B8 Activo dado de baja con OT pendiente: no se inicia ni reajusta ni se reporta (409); sí se cancela', 'HU-01 → HU-03/05/06/07')
def _():
    o = ctx['pendienteBaja']
    comprobar(o, 'no hay otra preventiva pendiente con técnico')
    activo_id = o['activo']['id']
    estado, baja = admin.pet('DELETE', f'/api/activos/{activo_id}')
    espera(estado, 200, baja)
    comprobar(baja['resultado'] == 'DADO_DE_BAJA', baja['resultado'])
    usuario, s = tec_de(o)
    r_ini = s.pet('POST', f'/api/ejecuciones/{o["id"]}/inicio')
    r_patch = plan.pet('PATCH', f'/api/ordenes/{o["id"]}', {'duracionEstimadaHoras': 2})
    r_av = s.pet('POST', '/api/averias', {'activoId': activo_id, 'descripcion': 'x', 'gravedad': 'CRITICA'})
    _, det = plan.pet('GET', f'/api/ordenes/{o["id"]}')
    r_can = plan.pet('POST', f'/api/ordenes/{o["id"]}/cancelacion', {'motivo': 'Activo dado de baja (recorrido)'})
    _, h = plan.pet('GET', f'/api/historico/activos/{activo_id}?tamano=100')
    r = [r_ini[0], r_patch[0], r_av[0], r_can[0]]
    comprobar(r == [409, 409, 409, 200], f'{r} {json.dumps(r_ini[1], ensure_ascii=False)[:150]}')
    comprobar(det.get('activoDeBaja') is True, f'activoDeBaja={det.get("activoDeBaja")}')
    ids = [i['id'] if 'id' in i else i.get('ordenId') for i in h['intervenciones']['contenido']]
    comprobar(o['id'] in ids, 'la cancelada no sale en el histórico')
    return f'{o["activo"]["codigo"]} DADO_DE_BAJA; inicio/PATCH/avería/cancelar = {r}; activoDeBaja=true; la cancelada sale en el histórico'


# ============================================================== Resumen

for rec in ('A', 'B'):
    filas = [x for x in resultados if x[0] == rec]
    ok = sum(1 for x in filas if x[3])
    print(f'\n== Recorrido {rec}: {ok}/{len(filas)} ==')
    for _, nombre, hu, bien, detalle in filas:
        print(f'[{"OK" if bien else "FALLO"}] {nombre} [{hu}] — {detalle}')
total_ok = sum(1 for x in resultados if x[3])
print(f'\nTOTAL: {total_ok}/{len(resultados)}')
sys.exit(0 if total_ok == len(resultados) else 1)
