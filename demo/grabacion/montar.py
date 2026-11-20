"""Monta la demo a partir de lo grabado por `grabar.py` (en `salida/`).

- Convierte cada `.webm` a `.mp4` H.264 (se abre en cualquier navegador) en `demo/video/`.
- Saca un póster `.jpg` por vídeo.
- Concatena las historias y el flujo en `demo-completa.mp4` (con `inicio` de cada una).
- Monta el vídeo corto (~18 s) con los tramos marcados con `clip`/`fin_clip`.
- Escribe `demo/datos.js`, que lee `demo/index.html`.

Necesita ffmpeg: usa el del paquete `imageio-ffmpeg` (pip install imageio-ffmpeg) o, si no está,
el `ffmpeg` del PATH.
Uso: python demo/grabacion/montar.py
"""
import datetime
import json
import shutil
import subprocess
from pathlib import Path

RAIZ = Path(__file__).resolve().parent
SALIDA = RAIZ / "salida"
DEMO = RAIZ.parent
VIDEO = DEMO / "video"
ORDEN = ["01-activos", "02-planes", "03-ordenes", "04-mis-ordenes", "05-ejecucion", "06-averias",
         "07-historico", "08-indicadores", "09-flujo"]
X264 = ["-c:v", "libx264", "-preset", "slow", "-crf", "30", "-pix_fmt", "yuv420p", "-r", "25",
        "-movflags", "+faststart", "-an"]

try:
    import imageio_ffmpeg
    FFMPEG = imageio_ffmpeg.get_ffmpeg_exe()
except ImportError:
    FFMPEG = shutil.which("ffmpeg")


def ff(*args):
    subprocess.run([FFMPEG, "-y", "-loglevel", "error", *map(str, args)], check=True)


def duracion(ruta):
    """Duración en segundos leyendo la salida de ffmpeg (sin ffprobe)."""
    r = subprocess.run([FFMPEG, "-i", str(ruta)], capture_output=True, text=True, encoding="utf-8", errors="replace")
    linea = next(l for l in r.stderr.splitlines() if "Duration:" in l)
    h, m, s = linea.split("Duration:")[1].split(",")[0].strip().split(":")
    return round(int(h) * 3600 + int(m) * 60 + float(s), 2)


def poster(mp4, t, jpg):
    ff("-ss", f"{t:.2f}", "-i", mp4, "-frames:v", "1", "-q:v", "4", jpg)


def main():
    VIDEO.mkdir(exist_ok=True)
    historias, inicio = [], 0.0
    for ident in ORDEN:
        meta = json.loads((SALIDA / f"{ident}.json").read_text("utf-8"))
        mp4 = VIDEO / f"{ident}.mp4"
        print("convirtiendo", ident, flush=True)
        ff("-i", SALIDA / f"{ident}.webm", *X264, mp4)
        d = duracion(mp4)
        primer = meta["escenarios"][0]["t"] if meta["escenarios"] else 3
        poster(mp4, min(primer + 3, d - 1), VIDEO / f"{ident}.jpg")
        historias.append({
            "id": ident, "spec": meta["spec"], "titulo": meta["titulo"], "rol": meta["rol"],
            "historia": meta["historia"],
            "escenarios": [{"titulo": e["titulo"], "criterio": e["criterio"], "t": e["t"]} for e in meta["escenarios"]],
            "duracion": d, "inicio": round(inicio, 2),
            "video": f"video/{ident}.mp4", "poster": f"video/{ident}.jpg",
        })
        inicio += d

    print("concatenando la demo completa", flush=True)
    lista = VIDEO / "lista.txt"
    lista.write_text("".join(f"file '{h['id']}.mp4'\n" for h in historias), "utf-8")
    ff("-f", "concat", "-safe", "0", "-i", lista, "-c", "copy", "-movflags", "+faststart", VIDEO / "demo-completa.mp4")
    lista.unlink()

    print("montando el vídeo corto", flush=True)
    meta = json.loads((SALIDA / "corto.json").read_text("utf-8"))
    clips = meta["clips"]
    filtros = "".join(f"[0:v]trim=start={c['desde']}:end={c['hasta']},setpts=PTS-STARTPTS[c{i}];" for i, c in enumerate(clips))
    filtros += "".join(f"[c{i}]" for i in range(len(clips))) + f"concat=n={len(clips)}:v=1:a=0[v]"
    corto = VIDEO / "corto.mp4"
    ff("-i", SALIDA / "corto.webm", "-filter_complex", filtros, "-map", "[v]", *X264, corto)
    poster(corto, 1.5, VIDEO / "corto.jpg")
    t, escenas = 0.0, []
    for c in clips:
        escenas.append({"titulo": c["titulo"], "criterio": c["criterio"], "t": round(t, 2)})
        t += c["hasta"] - c["desde"]

    datos = {
        "completa": "video/demo-completa.mp4",
        "duracion": round(inicio, 2),
        "historias": historias,
        "corto": {"video": "video/corto.mp4", "poster": "video/corto.jpg", "duracion": duracion(corto),
                  "titulo": meta["titulo"], "historia": meta["historia"], "escenarios": escenas},
        "generado": datetime.datetime.now().astimezone().isoformat(timespec="seconds"),
    }
    (DEMO / "datos.js").write_text("window.DEMO = " + json.dumps(datos, ensure_ascii=False, indent=2) + ";\n", "utf-8")
    total = sum(f.stat().st_size for f in VIDEO.iterdir())
    print(f"Listo: {len(historias)} vídeos + completo + corto; {total / 1e6:.1f} MB en demo/video/")


if __name__ == "__main__":
    main()
