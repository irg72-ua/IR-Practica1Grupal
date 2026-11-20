"""Graba los vídeos de la demo.

Uso (desde la raíz del repositorio, con la app levantada):
    python demo/grabacion/grabar.py hu01 hu02 ... hu08 flujo corto
    python demo/grabacion/grabar.py todo
Opciones: --sin-reinicio (no reinicia los datos antes de cada vídeo; solo para ensayar).

Cada vídeo modifica datos, así que por defecto se reinician (`docker compose down -v` + `up -d`)
antes de cada uno: todos empiezan con los datos de ejemplo recién cargados.
Después: python demo/grabacion/montar.py
"""
import sys

import comun
import historias

ORDEN = ["hu01", "hu02", "hu03", "hu04", "hu05", "hu06", "hu07", "hu08", "flujo", "corto"]


def main(args):
    reiniciar = "--sin-reinicio" not in args
    pedidos = [a for a in args if not a.startswith("--")]
    if pedidos == ["todo"]:
        pedidos = ORDEN
    for nombre in pedidos:
        if reiniciar:
            comun.reiniciar_datos()
        print(f"== Grabando {nombre}", flush=True)
        getattr(historias, nombre)()


if __name__ == "__main__":
    main(sys.argv[1:])
