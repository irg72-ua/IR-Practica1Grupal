"""Utilidades comunes para grabar la demo de SI-12 con Playwright.

Cada vídeo se graba con un contexto de Chromium a 1280×720 (`record_video`). Cada escenario
empieza con un rótulo superpuesto («HU-0N · CAm — título») y el script apunta su segundo de
inicio. Al terminar se guarda `salida/<id>.webm` y `salida/<id>.json` (escenarios con `t`), que
`montar.py` convierte en los .mp4, los pósteres, el vídeo completo y `datos.js`.

Requisitos: Python con `playwright` (y `playwright install chromium`) y la app levantada con
`docker compose up --build` en http://localhost:8080 con los datos de ejemplo recién cargados.
La contraseña `demo1234` es la de PRUEBA de los datos de ejemplo (README), no una credencial real.
"""
import json
import shutil
import subprocess
import time
import urllib.request
from pathlib import Path

from playwright.sync_api import sync_playwright

BASE = "http://localhost:8080"
CLAVE = "demo1234"
ANCHO, ALTO = 1280, 720
RAIZ = Path(__file__).resolve().parent
REPO = RAIZ.parent.parent
SALIDA = RAIZ / "salida"

# Cursor visible y resaltado de los clics (se inyecta en cada página).
CURSOR_JS = """
(() => {
  if (window.__cursorDemo) return; window.__cursorDemo = true;
  const poner = () => {
    if (!document.body) return requestAnimationFrame(poner);
    const c = document.createElement('div');
    c.id = '__cursor';
    c.style.cssText = 'position:fixed;left:-50px;top:-50px;width:22px;height:22px;margin:-11px 0 0 -11px;' +
      'border-radius:50%;background:rgba(249,115,22,.35);border:2px solid #c2410c;z-index:2147483647;' +
      'pointer-events:none;transition:transform .12s, left .18s ease-out, top .18s ease-out';
    document.body.appendChild(c);
    addEventListener('mousemove', (e) => { c.style.left = e.clientX + 'px'; c.style.top = e.clientY + 'px'; }, true);
    addEventListener('mousedown', () => { c.style.transform = 'scale(.6)'; }, true);
    addEventListener('mouseup', () => { c.style.transform = 'scale(1)'; }, true);
  };
  poner();
})();
"""

ROTULO_JS = """
([titulo, sub]) => {
  document.getElementById('__rotulo')?.remove();
  const r = document.createElement('div');
  r.id = '__rotulo';
  r.style.cssText = 'position:fixed;left:50%;bottom:28px;transform:translateX(-50%);z-index:2147483646;' +
    'background:rgba(31,41,51,.94);color:#fff;padding:14px 26px;border-radius:12px;border-left:6px solid #f97316;' +
    'font:600 22px/1.3 Inter,system-ui,sans-serif;box-shadow:0 10px 30px rgba(0,0,0,.35);max-width:1100px;text-align:left;pointer-events:none';
  r.innerHTML = (sub ? '<div style="font:700 13px/1 Inter,system-ui;letter-spacing:.12em;color:#fdba74;margin-bottom:6px">' + sub + '</div>' : '') + titulo;
  document.body.appendChild(r);
}
"""

PORTADA_HTML = """<!doctype html><html lang="es"><head><meta charset="utf-8"><style>
body{{margin:0;height:100vh;display:flex;align-items:center;justify-content:center;
background:#1f2933 linear-gradient(135deg,#1f2933,#323f4b);font-family:Inter,system-ui,sans-serif;color:#fff}}
.c{{max-width:980px;padding:0 60px;border-left:8px solid #f97316}}
.k{{font:700 18px/1 Inter,system-ui;letter-spacing:.14em;color:#fdba74;text-transform:uppercase}}
h1{{font-size:46px;margin:14px 0 18px;line-height:1.15}} p{{font-size:23px;line-height:1.5;color:#e4e7eb;margin:0}}
em{{font-style:normal;color:#fdba74;font-weight:600}} .r{{margin-top:22px;font-size:18px;color:#9aa5b1}}
</style></head><body><div class="c"><div class="k">{spec}</div><h1>{titulo}</h1><p>{historia}</p>
<div class="r">{rol}</div></div></body></html>"""


def esperar_app(segundos=240):
    """Espera a que el backend responda (401 sin sesión) tras levantar los contenedores."""
    fin = time.time() + segundos
    while time.time() < fin:
        try:
            urllib.request.urlopen(BASE + "/api/auth/sesion", timeout=3)
            return
        except urllib.error.HTTPError as e:
            if e.code in (401, 403, 200):
                return
        except Exception:
            pass
        time.sleep(2)
    raise RuntimeError("La aplicación no responde en " + BASE)


def reiniciar_datos():
    """`docker compose down -v` + `up -d`: datos de ejemplo recién cargados (fechas relativas a hoy)."""
    print("Reiniciando los datos de ejemplo…", flush=True)
    subprocess.run(["docker", "compose", "down", "-v"], cwd=REPO, check=True, capture_output=True)
    subprocess.run(["docker", "compose", "up", "-d"], cwd=REPO, check=True, capture_output=True)
    esperar_app()
    time.sleep(2)


class Grabacion:
    """Contexto de grabación de un vídeo (una historia, el flujo o el corto)."""

    def __init__(self, ident, spec, titulo, rol, historia, lento=180):
        self.meta = {"id": ident, "spec": spec, "titulo": titulo, "rol": rol, "historia": historia,
                     "escenarios": []}
        self.lento = lento
        self.errores = []

    # ---------------------------------------------------------------- ciclo de vida
    def __enter__(self):
        SALIDA.mkdir(exist_ok=True)
        self.dir_tmp = SALIDA / ("_tmp_" + self.meta["id"])
        shutil.rmtree(self.dir_tmp, ignore_errors=True)
        self.pw = sync_playwright().start()
        self.nav = self.pw.chromium.launch(slow_mo=self.lento)
        self.ctx = self.nav.new_context(
            viewport={"width": ANCHO, "height": ALTO}, locale="es-ES",
            record_video_dir=str(self.dir_tmp), record_video_size={"width": ANCHO, "height": ALTO})
        self.ctx.add_init_script(CURSOR_JS)
        self.page = self.ctx.new_page()
        self.page.set_default_timeout(15000)
        self.page.on("pageerror", lambda e: self.errores.append(str(e)))
        self.t0 = time.monotonic()
        return self

    def __exit__(self, tipo, valor, traza):
        if tipo is not None:
            self.page.screenshot(path=str(SALIDA / f"{self.meta['id']}_ERROR.png"))
        self.pausa(1.5)
        video = self.page.video
        self.ctx.close()
        ruta = video.path()
        self.nav.close()
        self.pw.stop()
        if tipo is None:
            shutil.move(ruta, SALIDA / f"{self.meta['id']}.webm")
            self.meta["errores_js"] = self.errores
            (SALIDA / f"{self.meta['id']}.json").write_text(json.dumps(self.meta, ensure_ascii=False, indent=2), "utf-8")
            print(f"[{self.meta['id']}] {len(self.meta['escenarios'])} escenarios; errores JS: {len(self.errores)}")
        shutil.rmtree(self.dir_tmp, ignore_errors=True)
        return False

    def ahora(self):
        return round(time.monotonic() - self.t0, 2)

    # ---------------------------------------------------------------- piezas de vídeo
    def portada(self, segundos=5):
        m = self.meta
        self.page.set_content(PORTADA_HTML.format(**m))
        self.pausa(segundos)

    def escenario(self, titulo, criterio="", segundos=2.6):
        """Apunta el inicio del escenario y muestra el rótulo; se quita al cambiar de página o con `quitar_rotulo`."""
        self.meta["escenarios"].append({"titulo": titulo, "criterio": criterio, "t": self.ahora()})
        print(f"  · {criterio} {titulo}", flush=True)
        self.rotulo(titulo, criterio)
        self.pausa(segundos)
        self.minimizar_rotulo()

    def minimizar_rotulo(self):
        """Tras la presentación, el rótulo pasa a una etiqueta pequeña arriba a la derecha."""
        try:
            self.page.evaluate("""() => { const r = document.getElementById('__rotulo'); if (!r) return;
              r.style.transition = 'all .35s'; r.style.left = 'auto'; r.style.right = '16px'; r.style.bottom = 'auto';
              r.style.top = '68px'; r.style.transform = 'none'; r.style.padding = '6px 12px'; r.style.fontSize = '13px';
              r.style.opacity = '.9'; r.style.maxWidth = '420px'; r.style.borderLeftWidth = '4px';
              const k = r.firstElementChild; if (k && k.tagName === 'DIV') { k.style.fontSize = '10px'; k.style.marginBottom = '2px'; } }""")
        except Exception:
            pass

    def rotulo(self, titulo, sub=""):
        try:
            self.page.evaluate(ROTULO_JS, [titulo, sub])
        except Exception:
            pass

    def quitar_rotulo(self):
        try:
            self.page.evaluate("document.getElementById('__rotulo')?.remove()")
        except Exception:
            pass

    def clip(self, titulo, sub):
        """Abre un tramo del vídeo corto: rótulo grande fijo y marca de inicio (lo cierra `fin_clip`)."""
        self.meta.setdefault("clips", []).append({"titulo": titulo, "criterio": sub, "desde": self.ahora()})
        self.meta["escenarios"].append({"titulo": titulo, "criterio": sub, "t": self.ahora()})
        self.rotulo(titulo, sub)

    def fin_clip(self):
        self.meta["clips"][-1]["hasta"] = self.ahora()
        self.quitar_rotulo()

    def pausa(self, segundos=1.5):
        self.page.wait_for_timeout(int(segundos * 1000))

    # ---------------------------------------------------------------- navegación
    def entrar(self, usuario, clave=CLAVE, esperar=True):
        p = self.page
        if "/login" not in p.url:
            p.goto(BASE + "/login")
        p.get_by_label("Usuario").fill(usuario)
        p.get_by_label("Contraseña").fill(clave)
        p.get_by_role("button", name="Entrar").click()
        if esperar:
            p.wait_for_url(lambda u: "/login" not in u)
            p.wait_for_load_state("networkidle")
            self.pausa(0.8)

    def salir(self):
        """Cierra la sesión con el botón de la cabecera (antes cierra la ficha lateral si está abierta)."""
        cerrar = self.page.locator(".ant-drawer-close").filter(visible=True)
        if cerrar.count():
            cerrar.last.click()
            self.pausa(0.6)
        self.page.get_by_role("button", name="Cerrar sesión").click()
        self.page.wait_for_url(lambda u: "/login" in u)
        self.pausa(0.6)

    def ir(self, ruta):
        self.page.goto(BASE + ruta)
        self.page.wait_for_load_state("networkidle")
        self.pausa(0.6)

    def menu(self, etiqueta):
        self.page.locator(".ant-layout-sider .ant-menu").get_by_text(etiqueta, exact=True).click()
        self.page.wait_for_load_state("networkidle")
        self.pausa(0.6)

    def mover(self, locator):
        """Lleva el cursor al elemento (para señalar algo sin pulsarlo); antes lo hace visible."""
        try:
            locator.scroll_into_view_if_needed(timeout=5000)
        except Exception:
            pass
        caja = locator.bounding_box()
        if caja:
            self.page.mouse.move(caja["x"] + caja["width"] / 2, caja["y"] + caja["height"] / 2, steps=12)
        self.pausa(0.8)

    def clic(self, locator):
        self.mover(locator)
        locator.click()

    def escribir(self, locator, texto):
        self.mover(locator)
        locator.click()
        locator.fill("")
        locator.press_sequentially(str(texto), delay=40)

    def elegir(self, combobox, texto, opcion=None):
        """Select de Ant Design: abre, escribe y elige la opción que contiene `opcion` (o `texto`)."""
        self.mover(combobox)
        combobox.click()
        if texto:
            self.page.keyboard.type(texto, delay=50)
        self.pausa(0.5)
        self.page.locator(".ant-select-dropdown:visible .ant-select-item-option",
                          has_text=opcion or texto).first.click()
        self.page.wait_for_load_state("networkidle")
        self.pausa(0.6)

    def ver(self, texto, segundos=1.6):
        """Espera a que se vea un texto y deja una pausa para leerlo."""
        self.page.get_by_text(texto).first.wait_for(state="visible")
        self.pausa(segundos)

    def modal(self):
        return self.page.get_by_role("dialog").filter(visible=True).last
