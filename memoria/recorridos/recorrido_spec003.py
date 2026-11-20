"""Recorrido V1–V18 del quickstart de spec-003 por API (solo biblioteca estándar).

Uso: python recorrido_spec003.py http://localhost:8080
Necesita los datos de ejemplo recién cargados (docker compose down -v && up --build).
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
LUNES = HOY - datetime.timedelta(days=HOY.weekday())
resultados = []
# Planes ACTIVO de V1_2 (Planta Valencia): se revisan en cada generación, pero ninguno entra en
# el horizonte ni tiene orden abierta, así que solo suman a «planesRevisados».
PLANES_V1_2 = 16


class Sesion:
    def __init__(self, usuario):
        self.opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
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


def fecha(dias):
    return str(HOY + datetime.timedelta(days=dias))


plan_s = Sesion('planificador')
admin = Sesion('admin')
tec = Sesion('tecnico1')
fia = Sesion('fiabilidad')

_, lista_activos = plan_s.pet('GET', '/api/activos?incluirBaja=true')
ACT = {a['codigo']: a for a in (lista_activos or [])} if isinstance(lista_activos, list) else {}
ctx = {}


def carga(semana=None):
    estado, cuerpo = plan_s.pet('GET', f'/api/ordenes/carga?semana={semana or HOY}')
    comprobar(estado == 200, f'GET carga → {estado}')
    return {c['tecnico']['nombreCompleto']: c for c in cuerpo}


def horas(c, nombre):
    return float(c[nombre]['horasProgramadas'])


def otras_de_ana(semana, excluir):
    """Horas de las demás órdenes de Ana en esa semana que cuentan en la carga (activo no de baja).
    Según el día de la semana, la orden de PL-1 (D+3) cae en la semana siguiente."""
    return sum(float(o['duracionEstimadaHoras']) for o in abiertas(semana)
               if o['id'] != excluir and o['tecnico'] and o['tecnico']['nombreCompleto'] == 'Ana López'
               and not o['activoDeBaja'])


def abiertas(semana=None, **filtros):
    extra = ''.join(f'&{k}={v}' for k, v in filtros.items())
    estado, cuerpo = plan_s.pet('GET', f'/api/ordenes?semana={semana or HOY}&tamano=100{extra}')
    comprobar(estado == 200, f'GET ordenes → {estado} {cuerpo}')
    return cuerpo['contenido']


def orden_de(codigo, tipo='PREVENTIVA', semana=None, **filtros):
    candidatas = [o for o in abiertas(semana, **filtros) if o['activo']['codigo'] == codigo and o['tipo'] == tipo]
    comprobar(candidatas, f'no hay orden {tipo} de {codigo}')
    return candidatas[0]


def generar():
    estado, cuerpo = plan_s.pet('POST', '/api/ordenes/generacion')
    comprobar(estado == 200, f'generación → {estado} {cuerpo}')
    return cuerpo


def plan_de(codigo, tipo):
    estado, planes = plan_s.pet('GET', f"/api/planes?activoId={ACT[codigo]['id']}")
    comprobar(estado == 200, f'planes {codigo} → {estado}')
    return next(p for p in planes if p['tipoPeriodicidad'] == tipo)


@paso('V1 carga de la semana y lista inicial', 'CA6, casos límite')
def v1():
    c = carga()
    comprobar(set(c) == {'Ana López', 'Bruno Martín', 'Carla Ruiz'}, f'técnicos {list(c)}')
    comprobar(horas(c, 'Ana López') == 6 and horas(c, 'Bruno Martín') == 3 and horas(c, 'Carla Ruiz') == 0,
              {k: v['horasProgramadas'] for k, v in c.items()})
    sin = abiertas(sinTecnico='true')
    comprobar(len(sin) == 1 and sin[0]['tipo'] == 'CORRECTIVA' and sin[0]['prioridad'] == 'CRITICA', sin)
    ot_b = orden_de('CMP-02')
    comprobar(ot_b['retrasada'] is True, ot_b)
    return (f"Ana 6 h ({c['Ana López']['porcentaje']} %), Bruno 3 h con OT-d y la correctiva OT-f, Carla 0 h; "
            f"sin asignar: OT-{sin[0]['id']} (correctiva crítica); OT-{ot_b['id']} retrasada")


@paso('V2 generación manual', 'CA1, CA2, CA3, CA5, CA17')
def v2():
    r = generar()
    por_activo = {o['activo']['codigo']: o for o in r['ordenesCreadas']}
    comprobar(set(por_activo) == {'PRN-01', 'CMP-01'}, r)
    pl1, pl4 = por_activo['PRN-01'], por_activo['CMP-01']
    comprobar(pl1['fechaProgramada'] == fecha(3) and pl1['prioridad'] == 'ALTA', pl1)
    comprobar(pl4['fechaProgramada'] == fecha(0), pl4)
    comprobar(r['planesRevisados'] == 7 + PLANES_V1_2 and r['planesConOrdenAbierta'] == 4, r)
    ctx['pl1'], ctx['pl4'] = pl1['id'], pl4['id']
    tecnicos = {o['tecnico']['nombreCompleto'] if o['tecnico'] else None for o in r['ordenesCreadas']}
    return (f"2 creadas: OT-{pl1['id']} (PL-1, {pl1['fechaProgramada']}, ALTA, {pl1['tecnico']['nombreCompleto']}) "
            f"y OT-{pl4['id']} (PL-4, hoy, {pl4['tecnico']['nombreCompleto']}); revisados 7 + {PLANES_V1_2} de V1_2, ya con orden 4; "
            f"técnicos: {sorted(t for t in tecnicos if t)}")


@paso('V3 segunda generación sin duplicados', 'CA3, SC-001')
def v3():
    r = generar()
    comprobar(r['ordenesCreadas'] == [] and r['planesConOrdenAbierta'] == 6, r)
    return '0 creadas; 6 planes ya con orden abierta'


@paso('V4 detalle de la orden de PL-1', 'CA1')
def v4():
    e, d = plan_s.pet('GET', f"/api/ordenes/{ctx['pl1']}")
    textos = [p['texto'] for p in d['checklist']]
    comprobar(e == 200 and len(textos) == 4 and 'Revisar manómetro analógico' not in textos and d['prioridad'] == 'ALTA',
              (e, d))
    return f"checklist de Prensa con 4 puntos vigentes ({sum(p['critico'] for p in d['checklist'])} críticos), ALTA"


@paso('V5 cambiar la prioridad del plan no cambia la orden', 'CA14')
def v5():
    plan = plan_de('PRN-01', 'TIEMPO')
    entrada = {k: plan.get(k) for k in ('descripcion', 'tipoPeriodicidad', 'intervalo', 'fechaInicio',
                                        'duracionEstimadaHoras')}
    entrada['prioridad'] = 'MEDIA'
    e, _ = plan_s.pet('PUT', f"/api/planes/{plan['id']}", entrada)
    _, d = plan_s.pet('GET', f"/api/ordenes/{ctx['pl1']}")
    comprobar(e == 200 and d['prioridad'] == 'ALTA', (e, d['prioridad']))
    return 'PL-1 pasa a MEDIA; su orden sigue en ALTA'


@paso('V6 reasignar la orden de PL-4 a tecnico1', 'CA7')
def v6():
    antes = carga()
    ana = next(c for c in antes.values() if c['tecnico']['nombreCompleto'] == 'Ana López')['tecnico']['id']
    ctx['ana'] = ana
    e, r = plan_s.pet('PATCH', f"/api/ordenes/{ctx['pl4']}", {'tecnicoId': ana})
    despues = carga()
    comprobar(e == 200 and r['tecnico']['id'] == ana, (e, r))
    d_carla = horas(despues, 'Carla Ruiz') - horas(antes, 'Carla Ruiz')
    d_ana = horas(despues, 'Ana López') - horas(antes, 'Ana López')
    comprobar(d_carla == -1.5 and d_ana == 1.5, (d_carla, d_ana))
    return f'Carla −1,5 h y Ana +1,5 h (Ana {horas(despues, "Ana López")} h)'


@paso('V7 mover OT-a a la semana siguiente', 'CA8')
def v7():
    ot_a = orden_de('CNV-01')
    ctx['ot_a'] = ot_a['id']
    siguiente = str(LUNES + datetime.timedelta(days=7))
    antes_esta, antes_sig = horas(carga(), 'Ana López'), horas(carga(siguiente), 'Ana López')
    e, _ = plan_s.pet('PATCH', f"/api/ordenes/{ot_a['id']}", {'fechaProgramada': fecha(7)})
    d_esta = horas(carga(), 'Ana López') - antes_esta
    d_sig = horas(carga(siguiente), 'Ana López') - antes_sig
    comprobar(e == 200 and d_esta == -1 and d_sig == 1, (e, d_esta, d_sig))
    return f"OT-{ot_a['id']} a {fecha(7)}: Ana −1 h esta semana y +1 h la siguiente"


@paso('V8 duración de OT-c a 38 h: aviso de sobrecarga', 'CA9')
def v8():
    ot_c = orden_de('PRN-01')
    if ot_c['id'] == ctx['pl1']:
        ot_c = next(o for o in abiertas() if o['activo']['codigo'] == 'PRN-01' and o['id'] != ctx['pl1'])
    e, r = plan_s.pet('PATCH', f"/api/ordenes/{ot_c['id']}", {'duracionEstimadaHoras': 38})
    c = carga()
    comprobar(e == 200 and r['avisos'] and c['Ana López']['porcentaje'] > 100, (e, r, c['Ana López']))
    return f"200 con aviso «{r['avisos'][0]}»; Ana al {c['Ana López']['porcentaje']} %"


@paso('V9 fechas y duraciones fuera de rango', 'CA10, CA18')
def v9():
    ruta = f"/api/ordenes/{ctx['pl1']}"
    estados = [plan_s.pet('PATCH', ruta, {'fechaProgramada': fecha(-1)})[0],
               plan_s.pet('PATCH', ruta, {'fechaProgramada': fecha(400)})[0],
               plan_s.pet('PATCH', ruta, {'duracionEstimadaHoras': 0})[0],
               plan_s.pet('PATCH', ruta, {'duracionEstimadaHoras': 41})[0],
               plan_s.pet('PATCH', ruta, {'duracionEstimadaHoras': 1.555})[0],
               plan_s.pet('PATCH', ruta, {})[0]]
    e404 = plan_s.pet('PATCH', '/api/ordenes/999999', {'duracionEstimadaHoras': 2})[0]
    comprobar(estados == [400] * 6 and e404 == 404, (estados, e404))
    return f'400 × 6 (ayer, +400 días, 0 h, 41 h, 1,555 h, sin cambios); orden inexistente → 404'


@paso('V9b técnico inexistente o inactivo → 400', 'CA18')
def v9b():
    ruta = f"/api/ordenes/{ctx['pl1']}"
    e1, r1 = plan_s.pet('PATCH', ruta, {'tecnicoId': 999999})
    # tecnico4 (inactivo) no se puede consultar por la API de esta spec: se comprueba aparte por SQL
    # (memoria/04-converge-spec-003.md §3.1). Aquí, un usuario sin rol TÉCNICO (el planificador).
    _, yo = plan_s.pet('GET', '/api/auth/yo')
    e2, r2 = plan_s.pet('PATCH', ruta, {'tecnicoId': (yo or {}).get('id', 2)})
    comprobar(e1 == 400 and r1['campos']['tecnicoId'] and e2 == 400, (e1, r1, e2, r2))
    return f"inexistente → 400 «{r1['campos']['tecnicoId']}»; planificador como técnico → 400"


@paso('V10 cancelar la orden de PL-4 y regenerar', 'CA12')
def v10():
    e, r = plan_s.pet('POST', f"/api/ordenes/{ctx['pl4']}/cancelacion", {'motivo': 'Parada de línea'})
    comprobar(e == 200 and r['estado'] == 'CANCELADA', (e, r))
    g = generar()
    nueva = [o for o in g['ordenesCreadas'] if o['activo']['codigo'] == 'CMP-01']
    comprobar(len(nueva) == 1, g)
    ctx['pl4_nueva'] = nueva[0]['id']
    return f"OT-{ctx['pl4']} cancelada; la generación crea OT-{nueva[0]['id']} para PL-4"


@paso('V11 cancelar sin motivo', 'CA12')
def v11():
    estados = [plan_s.pet('POST', f"/api/ordenes/{ctx['pl4_nueva']}/cancelacion", c)[0]
               for c in ({}, {'motivo': '   '})]
    comprobar(estados == [400, 400], estados)
    return '400 sin motivo y con solo espacios'


@paso('V12 reajustar una cancelada → 409', 'CA11')
def v12():
    canceladas = abiertas(estado='CANCELADA')
    comprobar(any(o['id'] == ctx['pl4'] for o in canceladas), canceladas)
    e, r = plan_s.pet('PATCH', f"/api/ordenes/{ctx['pl4']}", {'duracionEstimadaHoras': 3})
    comprobar(e == 409 and r['mensaje'] == 'La orden ya está cerrada.', (e, r))
    return '409 «La orden ya está cerrada.»'


@paso('V13 reajustar OT-d (en curso) → 409', 'casos límite')
def v13():
    ot_d = orden_de('CNV-02')
    e, r = plan_s.pet('PATCH', f"/api/ordenes/{ot_d['id']}", {'duracionEstimadaHoras': 3})
    comprobar(ot_d['estado'] == 'EN_CURSO' and e == 409, (ot_d['estado'], e, r))
    return f"OT-{ot_d['id']} en curso → 409 «{r['mensaje']}»"


@paso('V14 retirar CNV-01 con OT-a pendiente', 'CA22, HU-01-CA6')
def v14():
    e, r = admin.pet('DELETE', f"/api/activos/{ACT['CNV-01']['id']}")
    comprobar(e == 200 and r['resultado'] == 'DADO_DE_BAJA' and r.get('avisos'), (e, r))
    siguiente = str(LUNES + datetime.timedelta(days=7))
    ot_a = next(o for o in abiertas(siguiente) if o['id'] == ctx['ot_a'])
    c = carga(siguiente)
    otras = otras_de_ana(siguiente, ctx['ot_a'])
    e2, r2 = plan_s.pet('PATCH', f"/api/ordenes/{ctx['ot_a']}", {'duracionEstimadaHoras': 1.5})
    comprobar(ot_a['activoDeBaja'] is True and horas(c, 'Ana López') == otras and e2 == 409, (ot_a, c, otras, e2))
    return (f"DADO_DE_BAJA con aviso «{r['avisos'][0]}»; OT-{ctx['ot_a']} con activoDeBaja, ya no cuenta en la carga "
            f"de Ana la semana siguiente ({otras:g} h de otras órdenes) y PATCH → 409")


@paso('V15 generar con PL-6 en suspenso', 'CA21')
def v15():
    r = generar()
    comprobar(r['planesRevisados'] == 6 + PLANES_V1_2 and not any(o['activo']['codigo'] == 'CNV-01' for o in r['ordenesCreadas']), r)
    return f"planes revisados 6 + {PLANES_V1_2} de V1_2 (PL-6 en suspenso no entra); creadas {len(r['ordenesCreadas'])}"


@paso('V16 reactivar CNV-01', 'CA23')
def v16():
    e, _ = admin.pet('POST', f"/api/activos/{ACT['CNV-01']['id']}/reactivacion")
    siguiente = str(LUNES + datetime.timedelta(days=7))
    c = carga(siguiente)
    otras = otras_de_ana(siguiente, ctx['ot_a'])
    e2, _ = plan_s.pet('PATCH', f"/api/ordenes/{ctx['ot_a']}", {'duracionEstimadaHoras': 1.5})
    g = generar()
    comprobar(e == 200 and horas(c, 'Ana López') == otras + 1 and e2 == 200
              and not any(o['activo']['codigo'] == 'CNV-01' for o in g['ordenesCreadas']), (e, c, otras, e2, g))
    return 'reactivado; OT-a vuelve a contar (+1 h), el PATCH da 200 y generar no duplica PL-6'


@paso('V17 lectura de CMP-02 que deja PL-5 vencido', 'CA24, CA25')
def v17():
    antes = orden_de('CMP-02')
    e, _ = plan_s.pet('POST', f"/api/activos/{ACT['CMP-02']['id']}/lecturas", {'valorHoras': 2250})
    sigue = [o for o in abiertas() if o['activo']['codigo'] == 'CMP-02' and o['tipo'] == 'PREVENTIVA']
    g = generar()
    despues = orden_de('CMP-02')
    comprobar(e == 201 and len(sigue) == 1 and not any(o['activo']['codigo'] == 'CMP-02' for o in g['ordenesCreadas'])
              and despues['fechaProgramada'] == antes['fechaProgramada'] and despues['prioridad'] == antes['prioridad'],
              (e, sigue, g, despues))
    return (f"lectura 2.250 h (PL-5 a −50 h): no se crea nada al registrar ni al generar; OT-{antes['id']} sigue "
            f"con {antes['fechaProgramada']} y {antes['prioridad']}")


@paso('V18 otros roles sin acceso', 'CA13')
def v18():
    rutas = [('GET', f'/api/ordenes/carga?semana={HOY}', None), ('POST', '/api/ordenes/generacion', None),
             ('PATCH', f"/api/ordenes/{ctx['pl1']}", {'duracionEstimadaHoras': 3}),
             ('POST', f"/api/ordenes/{ctx['pl1']}/cancelacion", {'motivo': 'No'}),
             ('GET', '/api/ordenes', None), ('GET', f"/api/ordenes/{ctx['pl1']}", None)]
    estados = [s.pet(m, r, c)[0] for s in (tec, fia, admin) for (m, r, c) in rutas]
    _, d = plan_s.pet('GET', f"/api/ordenes/{ctx['pl1']}")
    comprobar(all(x == 403 for x in estados) and d['estado'] == 'PENDIENTE', estados)
    return f'403 × {len(estados)}; la orden de PL-1 sigue pendiente'


ok = sum(1 for r in resultados if r[2])
for nombre, ca, bien, detalle in resultados:
    print(f"{'OK ' if bien else 'MAL'} | {nombre} | {ca} | {detalle}")
print(f'TOTAL {ok}/{len(resultados)}')
