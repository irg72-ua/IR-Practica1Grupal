"""Recorrido V1–V20 del quickstart de spec-002 por API (solo biblioteca estándar).

Uso: python recorrido_spec002.py http://localhost:8080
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


plan_s = Sesion('planificador')
admin = Sesion('admin')
tec = Sesion('tecnico1')
fia = Sesion('fiabilidad')

_, lista = plan_s.pet('GET', '/api/activos?incluirBaja=true')
ACT = {a['codigo']: a for a in (lista or [])} if isinstance(lista, list) else {}
_, tipos = plan_s.pet('GET', '/api/tipos-activo')
TIPO = {t['nombre']: t['id'] for t in (tipos or [])} if isinstance(tipos, list) else {}
ctx = {}


def planes_de(codigo):
    estado, cuerpo = plan_s.pet('GET', f"/api/planes?activoId={ACT[codigo]['id']}")
    comprobar(estado == 200, f'GET planes {codigo} → {estado}')
    return cuerpo


def entrada(p, **cambios):
    datos = {k: p.get(k) for k in ('descripcion', 'tipoPeriodicidad', 'intervalo', 'fechaInicio',
                                   'duracionEstimadaHoras', 'prioridad')}
    datos.update(cambios)
    return datos


@paso('V1 planes de PRN-01', 'CA11')
def v1():
    ps = planes_de('PRN-01')
    pl1 = next(p for p in ps if p['tipoPeriodicidad'] == 'TIEMPO')
    pl2 = next(p for p in ps if p['tipoPeriodicidad'] == 'HORAS')
    comprobar(len(ps) == 2, f'{len(ps)} planes')
    comprobar(pl1['proximaFecha'] == str(HOY + datetime.timedelta(days=3)), pl1['proximaFecha'])
    comprobar(float(pl2['horasRestantes']) == 40, pl2['horasRestantes'])
    ctx['PL-2'] = pl2
    return f"PL-1 próxima {pl1['proximaFecha']} (D+3); PL-2 faltan {pl2['horasRestantes']} h"


@paso('V2 alta por tiempo en CNV-01', 'CA1')
def v2():
    manana = str(HOY + datetime.timedelta(days=1))
    e, p = plan_s.pet('POST', '/api/planes', {'activoId': ACT['CNV-01']['id'], 'descripcion': 'Revisión prueba',
                                               'tipoPeriodicidad': 'TIEMPO', 'intervalo': 30, 'fechaInicio': manana,
                                               'duracionEstimadaHoras': 1.5, 'prioridad': 'MEDIA'})
    comprobar(e == 201 and p['estado'] == 'ACTIVO' and p['proximaFecha'] == manana, f'{e} {p}')
    ctx['V2'] = p
    return f"201 ACTIVO, próxima {p['proximaFecha']}, avisos={p.get('avisos', [])}"


@paso('V3 alta por horas en CMP-01', 'CA4')
def v3():
    e, p = plan_s.pet('POST', '/api/planes', {'activoId': ACT['CMP-01']['id'], 'descripcion': 'Plan 500 h prueba',
                                               'tipoPeriodicidad': 'HORAS', 'intervalo': 500,
                                               'duracionEstimadaHoras': 2, 'prioridad': 'ALTA'})
    comprobar(e == 201 and float(p['horasReferencia']) == 5260 and float(p['proximasHoras']) == 5760, f'{e} {p}')
    ctx['V3'] = p
    return f"201 ref {p['horasReferencia']} → próxima {p['proximasHoras']}, faltan {p['horasRestantes']}"


@paso('V4 entradas inválidas', 'CA2, CA17')
def v4():
    base = {'activoId': ACT['CNV-01']['id'], 'descripcion': 'X', 'tipoPeriodicidad': 'TIEMPO', 'intervalo': 30,
            'fechaInicio': str(HOY), 'duracionEstimadaHoras': 1, 'prioridad': 'MEDIA'}
    casos = [({'intervalo': 0}, 'intervalo'), ({'intervalo': 1.5}, 'intervalo'), ({'intervalo': 4000}, 'intervalo'),
             ({'duracionEstimadaHoras': 45}, 'duracionEstimadaHoras'), ({'descripcion': ''}, 'descripcion')]
    salida = []
    for cambio, campo in casos:
        e, c = plan_s.pet('POST', '/api/planes', {**base, **cambio})
        comprobar(e == 400 and campo in (c.get('campos') or {}), f'{cambio} → {e} {c}')
        salida.append(f"{campo}: «{c['campos'][campo]}»")
    return '400 ×5 — ' + '; '.join(salida)


@paso('V5 PRN-03 de baja', 'CA3')
def v5():
    ps = planes_de('PRN-03')
    comprobar(len(ps) == 1 and ps[0]['estado'] == 'INACTIVO', ps)
    e, c = plan_s.pet('POST', '/api/planes', {'activoId': ACT['PRN-03']['id'], 'descripcion': 'X',
                                               'tipoPeriodicidad': 'TIEMPO', 'intervalo': 30, 'fechaInicio': str(HOY),
                                               'duracionEstimadaHoras': 1, 'prioridad': 'MEDIA'})
    comprobar(e == 409, f'{e} {c}')
    return f"PL-9 INACTIVO; POST → 409 «{c['mensaje']}»"


@paso('V6 PL-3 de 90 a 60 días', 'CA9')
def v6():
    pl3 = planes_de('PRN-02')[0]
    ctx['PL-3'] = pl3
    e, p = plan_s.pet('PUT', f"/api/planes/{pl3['id']}", entrada(pl3, intervalo=60))
    comprobar(e == 200 and p['proximaFecha'] == str(HOY - datetime.timedelta(days=10)), f'{e} {p}')
    return f"200, próxima {p['proximaFecha']} (D−10, vencida)"


@paso('V7 cambio de periodicidad', 'CA19')
def v7():
    p2 = ctx['V2']
    e, p = plan_s.pet('PUT', f"/api/planes/{p2['id']}", entrada(p2, tipoPeriodicidad='HORAS', intervalo=300,
                                                                 fechaInicio=None))
    comprobar(e == 200 and float(p['horasReferencia']) == 0 and float(p['proximasHoras']) == 300, f'{e} {p}')
    e2, c = plan_s.pet('PUT', f"/api/planes/{p2['id']}", entrada(p2, fechaInicio=None))
    comprobar(e2 == 400 and 'fechaInicio' in c['campos'], f'{e2} {c}')
    return f"a horas: ref {p['horasReferencia']} → {p['proximasHoras']}; a tiempo sin fecha → 400 «{c['campos']['fechaInicio']}»"


@paso('V8 prioridad de PL-2 a BAJA', 'CA20')
def v8():
    pl2 = ctx['PL-2']
    e, p = plan_s.pet('PUT', f"/api/planes/{pl2['id']}", entrada(pl2, prioridad='BAJA'))
    comprobar(e == 200 and p['prioridad'] == 'BAJA', f'{e} {p}')
    return '200 BAJA (la orden OT-c se comprueba por SQL)'


@paso('V9 desactivar PL-6', 'CA10')
def v9():
    pl6 = planes_de('CNV-01')
    pl6 = next(p for p in pl6 if p['descripcion'] != 'Revisión prueba')
    ctx['PL-6'] = pl6
    e, p = plan_s.pet('POST', f"/api/planes/{pl6['id']}/desactivacion")
    comprobar(e == 200 and p['estado'] == 'INACTIVO', f'{e} {p}')
    return f"200 INACTIVO ({pl6['descripcion']})"


@paso('V10 checklist de Cinta', 'CA7')
def v10():
    tipo = TIPO['Cinta transportadora']
    e, nuevo = plan_s.pet('POST', f'/api/checklists/{tipo}/puntos', {'texto': 'Revisar rodillos', 'critico': True})
    comprobar(e == 201, f'{e} {nuevo}')
    _, actuales = plan_s.pet('GET', f'/api/checklists/{tipo}')
    ids = [nuevo['id']] + [p['id'] for p in actuales if p['id'] != nuevo['id']]
    e2, _ = plan_s.pet('PUT', f'/api/checklists/{tipo}/orden', ids)
    _, det = plan_s.pet('GET', f"/api/planes/{ctx['PL-6']['id']}")
    textos = [p['texto'] for p in det['checklist']]
    comprobar(e2 == 200 and textos[0] == 'Revisar rodillos' and det['checklist'][0]['critico'], textos)
    return '201, 200; detalle de PL-6: ' + ' › '.join(textos)


@paso('V11 modificar y retirar en Prensa', 'CA8')
def v11():
    tipo = TIPO['Prensa hidráulica']
    _, actuales = plan_s.pet('GET', f'/api/checklists/{tipo}')
    e1, _ = plan_s.pet('PUT', f"/api/checklists/{tipo}/puntos/{actuales[0]['id']}",
                       {'texto': actuales[0]['texto'] + ' (revisado)', 'critico': True})
    e2, _ = plan_s.pet('DELETE', f"/api/checklists/{tipo}/puntos/{actuales[3]['id']}")
    _, despues = plan_s.pet('GET', f'/api/checklists/{tipo}')
    comprobar(e1 == 200 and e2 == 204 and len(despues) == len(actuales) - 1, despues)
    ctx['retirado'] = actuales[3]['texto']
    return f"200, 204; vigentes {len(despues)} (retirado «{actuales[3]['texto']}»; órdenes por SQL)"


@paso('V12 lectura 5.300 h en CMP-01', 'CA5, CA15')
def v12():
    e, r = plan_s.pet('POST', f"/api/activos/{ACT['CMP-01']['id']}/lecturas", {'valorHoras': 5300})
    comprobar(e == 201 and float(r['horasUso']) == 5300, f'{e} {r}')
    ps = {p['id']: p for p in planes_de('CMP-01')}
    pl4 = next(p for p in ps.values() if p['id'] != ctx['V3']['id'])
    comprobar(float(pl4['horasRestantes']) == 0 and float(ps[ctx['V3']['id']]['horasRestantes']) == 460, ps)
    return f"201 horasUso 5300; PL-4 faltan {pl4['horasRestantes']}, plan de V3 faltan {ps[ctx['V3']['id']]['horasRestantes']}"


@paso('V13 lecturas límite', 'CA6, CA18')
def v13():
    ruta = f"/api/activos/{ACT['CMP-01']['id']}/lecturas"
    e1, c1 = plan_s.pet('POST', ruta, {'valorHoras': 5100})
    e2, _ = plan_s.pet('POST', ruta, {'valorHoras': 5300})
    e3, c3 = plan_s.pet('POST', ruta, {'valorHoras': 10000000})
    comprobar((e1, e2, e3) == (400, 201, 400), (e1, e2, e3))
    return f"5100 → 400 «{c1['mensaje']}»; 5300 → 201; 10.000.000 → 400 «{c3['campos']['valorHoras']}»"


@paso('V14 PRN-02 de baja: planes en suspenso', 'CA13')
def v14():
    e, r = admin.pet('DELETE', f"/api/activos/{ACT['PRN-02']['id']}")
    comprobar(e == 200 and r['resultado'] == 'DADO_DE_BAJA', f'{e} {r}')
    pl3 = planes_de('PRN-02')[0]
    comprobar(pl3['estado'] == 'ACTIVO' and pl3['suspendido'], pl3)
    e2, _ = plan_s.pet('PUT', f"/api/planes/{pl3['id']}", entrada(pl3, intervalo=45))
    e3, _ = plan_s.pet('POST', f"/api/planes/{pl3['id']}/activacion")
    comprobar(e2 == 409 and e3 == 409, (e2, e3))
    return 'baja 200 DADO_DE_BAJA; PL-3 ACTIVO + suspendido=true; PUT 409; activación 409'


@paso('V15 reactivar PRN-02', 'CA14')
def v15():
    e, _ = admin.pet('POST', f"/api/activos/{ACT['PRN-02']['id']}/reactivacion")
    pl3 = planes_de('PRN-02')[0]
    comprobar(e == 200 and not pl3['suspendido'] and pl3['proximaFecha'] == str(HOY - datetime.timedelta(days=10)), pl3)
    return f"200; PL-3 suspendido=false, próxima {pl3['proximaFecha']} (vencida)"


@paso('V16 cambio de tipo de PRN-01', 'HU-01-CA4')
def v16():
    _, det = admin.pet('GET', f"/api/activos/{ACT['PRN-01']['id']}")
    datos = {'nombre': det['nombre'], 'tipoId': TIPO['Compresor'], 'lineaId': det['linea']['id'],
             'ubicacion': det['ubicacion']}
    e, r = admin.pet('PUT', f"/api/activos/{ACT['PRN-01']['id']}", datos)
    admin.pet('PUT', f"/api/activos/{ACT['PRN-01']['id']}", {**datos, 'tipoId': det['tipo']['id']})
    comprobar(e == 200 and r.get('avisos'), f'{e} {r}')
    return f"200 con aviso «{r['avisos'][0]}» (tipo restaurado después)"


@paso('V17 retirar activo nuevo sin planes', 'HU-01-CA7')
def v17():
    _, det = admin.pet('GET', f"/api/activos/{ACT['CNV-01']['id']}")
    e, nuevo = admin.pet('POST', '/api/activos', {'codigo': 'TST-02', 'nombre': 'Activo sin datos',
                                                   'tipoId': TIPO['Compresor'], 'lineaId': det['linea']['id'],
                                                   'ubicacion': 'Nave de pruebas'})
    e2, r = admin.pet('DELETE', f"/api/activos/{nuevo['id']}")
    comprobar(e == 201 and e2 == 200, (e, e2, r))
    return f"201; retirada → {r['resultado']} (verificadores provisionales de ordenes/averias)"


@paso('V18 técnico registra lectura', 'CA5')
def v18():
    e, r = tec.pet('POST', f"/api/activos/{ACT['CNV-01']['id']}/lecturas", {'valorHoras': 10})
    _, ls = tec.pet('GET', f"/api/activos/{ACT['CNV-01']['id']}/lecturas")
    comprobar(e == 201 and float(ls[0]['valorHoras']) == 10, (e, ls))
    return f"201; última lectura {ls[0]['valorHoras']} h por usuario {ls[0]['usuario']}"


@paso('V19 otros roles sin acceso a planes y checklists', 'CA12, CA21')
def v19():
    tipo = TIPO['Compresor']
    estados = []
    for s in (tec, fia, admin):
        estados += [s.pet('GET', f"/api/planes?activoId={ACT['PRN-01']['id']}")[0],
                    s.pet('POST', '/api/planes', {'activoId': ACT['PRN-01']['id'], 'descripcion': 'X',
                                                  'tipoPeriodicidad': 'TIEMPO', 'intervalo': 30,
                                                  'fechaInicio': str(HOY), 'duracionEstimadaHoras': 1,
                                                  'prioridad': 'MEDIA'})[0],
                    s.pet('PUT', f'/api/checklists/{tipo}/orden', [])[0]]
    comprobar(all(x == 403 for x in estados), estados)
    return f'403 × {len(estados)}'


@paso('V20 fiabilidad y admin sin lecturas', 'CA22')
def v20():
    ruta = f"/api/activos/{ACT['CNV-01']['id']}/lecturas"
    estados = [fia.pet('POST', ruta, {'valorHoras': 99})[0], admin.pet('POST', ruta, {'valorHoras': 99})[0]]
    _, det = plan_s.pet('GET', f"/api/activos/{ACT['CNV-01']['id']}")
    comprobar(estados == [403, 403] and float(det['horasUso']) == 10, (estados, det['horasUso']))
    return f"403, 403; horas de CNV-01 siguen en {det['horasUso']}"


ok = sum(1 for r in resultados if r[2])
for nombre, ca, bien, detalle in resultados:
    print(f"{'OK ' if bien else 'MAL'} | {nombre} | {ca} | {detalle}")
print(f'TOTAL {ok}/{len(resultados)}')
