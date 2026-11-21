"""Guion grabado de cada vídeo: un escenario con nombre por caso (correcto, error, permiso o estado).

Basado en `demo/guion_videos.md` (carpeta de la asignatura), las tablas N de los converge y los
criterios HU-0N-CAm de cada spec. Datos: los de ejemplo (V1_1 + V1_2) recién cargados.
"""
import datetime
import re

from comun import Grabacion

# --------------------------------------------------------------------------- utilidades de página


def nodo(g, texto):
    return g.page.locator(".ant-tree").get_by_text(texto, exact=False).first


def boton_popconfirm(g, nombre):
    return g.page.locator(".ant-popover:visible, .ant-popconfirm:visible").get_by_role("button", name=nombre).last


def campo(contenedor, etiqueta):
    """Campo de un formulario por su etiqueta, buscando dentro de su `form-item` (algunos formularios
    comparten ids y `get_by_label` apuntaría al campo de otro formulario montado pero oculto)."""
    item = contenedor.locator(".ant-form-item").filter(
        has=getattr(contenedor, "page", contenedor).locator("label", has_text=re.compile("^" + re.escape(etiqueta) + "$")))
    return item.locator("input, textarea").first


def campo_modal(g, etiqueta):
    return campo(g.modal(), etiqueta)


def cerrar_modal(g):
    g.clic(g.modal().get_by_role("button", name="Cancelar"))
    g.pausa(0.5)


def cerrar_cajon(g):
    g.clic(g.page.locator(".ant-drawer-close").filter(visible=True).last)
    g.pausa(0.8)


# --------------------------------------------------------------------------- HU-01


def hu01():
    with Grabacion(
        "01-activos", "001 · Jerarquía de activos y repuestos", "Jerarquía de activos y catálogo de repuestos",
        "Administrador de datos maestros (consulta: todos los roles)",
        "Como administrador de datos maestros quiero <em>organizar los activos en planta › línea › equipo</em> "
        "y mantener el catálogo de repuestos, para que cada intervención se asocie al equipo correcto.",
    ) as g:
        g.portada()
        p = g.page
        g.ir("/login")
        g.entrar("admin")
        g.ir("/activos")

        g.escenario("Árbol planta › línea › equipo con el estado de cada activo", "HU-01-CA14")
        g.mover(nodo(g, "Planta Alicante"))
        g.mover(nodo(g, "CMP-02"))
        p.mouse.wheel(0, 500)
        g.pausa(1.2)
        g.mover(nodo(g, "Planta Valencia"))
        p.mouse.wheel(0, -900)
        g.pausa(0.8)

        g.escenario("Alta de una planta, una línea y un activo", "HU-01-CA1")
        g.clic(p.get_by_role("button", name="Nueva planta"))
        g.escribir(campo_modal(g, "Nombre"), "Planta Castellón")
        g.clic(g.modal().get_by_role("button", name="Guardar"))
        g.pausa(1)
        fila = p.locator(".ant-tree-treenode", has_text="Planta Castellón").first
        fila.scroll_into_view_if_needed()
        g.clic(fila.get_by_role("button", name="Nueva línea"))
        g.escribir(campo_modal(g, "Nombre"), "Prensado")
        g.clic(g.modal().get_by_role("button", name="Guardar"))
        g.pausa(1)
        g.clic(p.get_by_role("button", name="Nuevo activo"))
        g.escribir(campo_modal(g, "Código"), "PRN-21")
        g.escribir(campo_modal(g, "Nombre"), "Prensa hidráulica 120 t")
        g.elegir(campo_modal(g, "Tipo"), "Prensa", "Prensa hidráulica")
        g.elegir(campo_modal(g, "Línea"), "Prensado", "Prensado")
        g.escribir(campo_modal(g, "Ubicación"), "Nave C1, puesto 1")
        g.clic(g.modal().get_by_role("button", name="Guardar"))
        g.ver("Activo PRN-21 creado.")
        nodo(g, "PRN-21").scroll_into_view_if_needed()
        g.mover(nodo(g, "PRN-21"))
        p.mouse.wheel(0, -2000)

        g.escenario("Campos obligatorios", "HU-01-CA3")
        g.clic(p.get_by_role("button", name="Nuevo activo"))
        g.clic(g.modal().get_by_role("button", name="Guardar"))
        g.pausa(2.2)

        g.escenario("Código repetido, sin distinguir mayúsculas", "HU-01-CA2")
        g.escribir(campo_modal(g, "Código"), "prn-01")
        g.escribir(campo_modal(g, "Nombre"), "Prensa duplicada")
        g.elegir(campo_modal(g, "Tipo"), "Prensa", "Prensa hidráulica")
        g.elegir(campo_modal(g, "Línea"), "Estampación", "Estampación")
        g.escribir(campo_modal(g, "Ubicación"), "Nave 1")
        g.clic(g.modal().get_by_role("button", name="Guardar"))
        g.pausa(2.5)
        cerrar_modal(g)

        g.escenario("Una línea con activos no se puede eliminar", "HU-01-CA5")
        fila = p.locator(".ant-tree-treenode", has_text="Estampación").first
        g.clic(fila.get_by_role("button", name="Eliminar"))
        g.clic(boton_popconfirm(g, "Eliminar"))
        g.pausa(2.5)

        g.escenario("Vincular y quitar repuestos admitidos", "HU-01-CA10, CA12")
        g.clic(nodo(g, "CNV-02"))
        g.pausa(1)
        cajon = g.modal()
        sel = cajon.locator(".ant-select").filter(has_text="Repuesto del catálogo").first
        g.mover(cajon.get_by_text("Repuestos admitidos"))
        g.clic(sel)
        p.keyboard.type("RD-6204", delay=50)
        g.pausa(0.5)
        p.locator(".ant-select-dropdown:visible .ant-select-item-option", has_text="RD-6204").first.click()
        g.clic(cajon.get_by_role("button", name="Vincular"))
        g.pausa(1.5)
        fila = cajon.locator("tr", has_text="RD-6204")
        g.clic(fila.get_by_role("button", name="Quitar"))
        g.pausa(1.5)
        cerrar_cajon(g)

        g.escenario("Tipos de activo: nombre repetido y tipo en uso", "HU-01-CA8, CA9")
        g.menu("Tipos de activo")
        g.clic(p.get_by_role("button", name="Nuevo tipo"))
        g.escribir(campo_modal(g, "Nombre"), "compresor")
        g.clic(g.modal().get_by_role("button", name="Guardar"))
        g.pausa(2.2)
        cerrar_modal(g)
        fila = p.locator("tr", has_text="Compresor")
        g.clic(fila.get_by_role("button", name="Eliminar"))
        g.clic(boton_popconfirm(g, "Eliminar"))
        g.pausa(2.5)

        g.escenario("Repuestos: un repuesto con consumos no se elimina", "HU-01-CA17")
        g.menu("Repuestos")
        fila = p.locator("tr", has_text="RD-6204")
        g.clic(fila.get_by_role("button", name="Eliminar"))
        g.clic(boton_popconfirm(g, "Eliminar"))
        g.pausa(2.5)

        g.escenario("Retirar un activo con órdenes abiertas (se da de baja) y reactivarlo", "HU-01-CA6, CA15, CA16")
        g.menu("Activos")
        g.clic(nodo(g, "CNV-01"))
        g.pausa(0.8)
        cajon = g.modal()
        g.clic(cajon.get_by_role("button", name="Retirar"))
        g.clic(boton_popconfirm(g, "Retirar"))
        g.pausa(2.5)
        cerrar_cajon(g)
        g.clic(p.get_by_role("switch", name="Mostrar dados de baja"))
        g.pausa(1)
        g.clic(nodo(g, "CNV-01"))
        g.pausa(1.5)
        g.clic(g.modal().get_by_role("button", name="Reactivar"))
        g.pausa(2)
        cerrar_cajon(g)

        g.escenario("El planificador solo consulta: sin tipos, repuestos ni botones de edición", "HU-01-CA13")
        g.salir()
        g.entrar("planificador")
        g.menu("Activos")
        g.mover(p.locator(".ant-layout-sider"))
        g.clic(nodo(g, "PRN-01"))
        g.pausa(2.5)
        cerrar_cajon(g)


# --------------------------------------------------------------------------- HU-02


def elegir_activo_planes(g, codigo):
    """Selector de activo de «Planes»."""
    g.elegir(g.page.get_by_role("combobox").first, codigo, codigo)
    g.pausa(0.6)


def tarjeta(g, texto):
    return g.page.locator(".ant-card", has_text=texto).last


def ficha_activo(g, codigo, de_baja=False):
    """Abre la ficha de un activo desde el árbol de «Activos» (filtrando por código)."""
    g.menu("Activos")
    g.escribir(g.page.get_by_placeholder("Buscar por código o nombre"), codigo)
    g.pausa(0.6)
    if de_baja:
        g.clic(g.page.get_by_role("switch", name="Mostrar dados de baja"))
    g.clic(nodo(g, codigo))
    g.pausa(1)
    return g.modal()


def hu02():
    hoy = datetime.date.today().strftime("%d/%m/%Y")
    with Grabacion(
        "02-planes", "002 · Planes preventivos", "Planes preventivos por tiempo o por horas de uso",
        "Planificador (lecturas: también el técnico)",
        "Como planificador quiero <em>definir planes de mantenimiento por tiempo o por horas de uso</em>, "
        "con un checklist por tipo de activo, para que las revisiones se hagan cuando tocan.",
    ) as g:
        g.portada()
        p = g.page
        g.ir("/login")
        g.entrar("planificador")
        g.menu("Planes")

        g.escenario("Planes de un activo con su próxima intervención", "HU-02-CA11")
        elegir_activo_planes(g, "PRN-01")
        g.mover(p.get_by_text("En 3 días").first)
        g.mover(p.get_by_text("Faltan 40 h").first)
        g.pausa(1.5)

        g.escenario("Valores fuera de rango y alta de un plan por tiempo", "HU-02-CA1, CA2, CA17")
        elegir_activo_planes(g, "CNV-01")
        g.clic(p.get_by_role("button", name="Nuevo plan"))
        m = g.modal()
        g.escribir(campo(m, "Descripción"), "Revisión quincenal de rodillos")
        intervalo = m.locator("[id$='intervalo']").first
        duracion = m.locator("[id$='duracionEstimadaHoras']").first
        g.escribir(intervalo, "0")
        g.escribir(duracion, "45")
        g.clic(campo(m, "Descripción"))
        g.pausa(2)
        g.escribir(intervalo, "15")
        fecha = campo(m, "Fecha de inicio")
        g.clic(fecha)
        fecha.fill(hoy)
        fecha.press("Enter")
        g.escribir(duracion, "1.5")
        g.clic(m.get_by_text("Media", exact=True))
        g.clic(m.get_by_role("button", name="Guardar"))
        g.ver("Plan creado.")

        g.escenario("Plan por horas de uso: toma las horas del activo como referencia", "HU-02-CA4")
        elegir_activo_planes(g, "CMP-01")
        g.clic(p.get_by_role("button", name="Nuevo plan"))
        m = g.modal()
        g.clic(m.get_by_text("Por horas de uso"))
        g.ver("Se tomarán 5260 h del activo como referencia.", 2.5)
        cerrar_modal(g)

        g.escenario("Cambiar el intervalo recalcula la próxima intervención", "HU-02-CA9")
        elegir_activo_planes(g, "PRN-02")
        t = p.locator(".ant-card", has_text="Revisión trimestral").last
        g.clic(t.get_by_role("button", name="Editar"))
        m = g.modal()
        g.escribir(m.locator("[id$='intervalo']").first, "60")
        g.clic(m.get_by_role("button", name="Guardar"))
        g.ver("Vencido hace 10 días", 2.5)

        g.escenario("Cambiar la periodicidad: de tiempo a horas toma las horas del activo", "HU-02-CA19")
        elegir_activo_planes(g, "PRN-01")
        t = tarjeta(g, "Revisión mensual de la prensa 250 t")
        g.clic(t.get_by_role("button", name="Editar"))
        m = g.modal()
        g.clic(m.get_by_text("Por horas de uso"))
        g.escribir(m.locator("[id$='intervalo']").first, "500")
        g.pausa(2.5)
        g.clic(m.get_by_role("button", name="Guardar"))
        g.pausa(2.5)

        g.escenario("De horas a tiempo se exige una fecha de inicio", "HU-02-CA19")
        t = tarjeta(g, "Cambio de aceite hidráulico")
        g.clic(t.get_by_role("button", name="Editar"))
        m = g.modal()
        g.clic(m.get_by_text("Por tiempo", exact=True))
        g.clic(m.get_by_role("button", name="Guardar"))
        g.pausa(3)
        cerrar_modal(g)

        g.escenario("Desactivar un plan", "HU-02-CA10")
        elegir_activo_planes(g, "CNV-01")
        t = tarjeta(g, "Engrase semanal")
        g.clic(t.get_by_role("button", name="Desactivar"))
        g.clic(boton_popconfirm(g, "Desactivar"))
        g.pausa(2.5)

        g.escenario("Un activo de baja no admite planes nuevos", "HU-02-CA3")
        elegir_activo_planes(g, "PRN-03")
        g.ver("El activo está dado de baja", 2.5)

        g.escenario("Checklist por tipo de activo: añadir, ordenar, editar y retirar", "HU-02-CA7, CA8")
        g.menu("Checklists")
        g.elegir(p.get_by_label("Tipo de activo"), "Cinta", "Cinta transportadora")
        nuevo = p.locator(".ant-card", has_text="Añadir punto")
        g.escribir(p.get_by_placeholder("Revisar nivel de aceite"), "Revisar rodillos de retorno")
        g.clic(nuevo.get_by_role("switch"))
        g.clic(nuevo.get_by_role("button").last)
        g.pausa(1.5)
        g.clic(p.get_by_role("button", name="Subir Revisar rodillos de retorno"))
        g.pausa(1.2)
        g.clic(p.get_by_role("button", name="Editar Revisar rodillos de retorno"))
        m = g.modal()
        caja = m.locator("input[type=text], input:not([type])").first
        g.escribir(caja, "Revisar rodillos de retorno y guías")
        g.clic(m.get_by_role("button", name="Guardar"))
        g.pausa(1.5)
        g.clic(p.get_by_role("button", name="Retirar Revisar rodillos de retorno y guías"))
        g.clic(boton_popconfirm(g, "Retirar"))
        g.pausa(2)

        g.escenario("Lectura de horas: se acepta y el contador no puede disminuir", "HU-02-CA5, CA6")
        g.salir()
        g.entrar("tecnico1")
        d = ficha_activo(g, "CMP-01")
        lectura = d.get_by_label("Nueva lectura (h)")
        lectura.scroll_into_view_if_needed()
        g.escribir(lectura, "5300")
        g.clic(d.get_by_role("button", name="Registrar"))
        g.ver("Lectura registrada", 2)
        g.escribir(lectura, "5100")
        g.clic(d.get_by_role("button", name="Registrar"))
        g.ver("El contador no puede disminuir", 2.5)

        g.escenario("Una lectura igual a las horas actuales se acepta", "HU-02-CA18")
        g.escribir(lectura, "5300")
        g.clic(d.get_by_role("button", name="Registrar"))
        g.ver("Lectura registrada", 2.5)
        cerrar_cajon(g)

        g.escenario("Activo de baja: sus planes quedan en suspenso", "HU-02-CA13")
        g.salir()
        g.entrar("admin")
        d = ficha_activo(g, "PRN-02")
        g.clic(d.get_by_role("button", name="Retirar"))
        g.clic(boton_popconfirm(g, "Retirar"))
        g.pausa(1.5)
        g.salir()
        g.entrar("planificador")
        g.menu("Planes")
        elegir_activo_planes(g, "PRN-02")
        g.ver("Suspendido", 3)

        g.escenario("Al reactivar el activo, sus planes se reanudan solos", "HU-02-CA14")
        g.salir()
        g.entrar("admin")
        d = ficha_activo(g, "PRN-02", de_baja=True)
        g.clic(d.get_by_role("button", name="Reactivar"))
        g.pausa(2)
        cerrar_cajon(g)
        g.salir()
        g.entrar("planificador")
        g.menu("Planes")
        elegir_activo_planes(g, "PRN-02")
        g.pausa(3)

        g.escenario("Una lectura actualiza a la vez las horas restantes de todos los planes por horas", "HU-02-CA15")
        elegir_activo_planes(g, "CMP-01")
        g.clic(p.get_by_role("button", name="Nuevo plan"))
        m = g.modal()
        g.escribir(campo(m, "Descripción"), "Revisión general cada 2.000 h")
        g.clic(m.get_by_text("Por horas de uso"))
        g.escribir(m.locator("[id$='intervalo']").first, "2000")
        g.escribir(m.locator("[id$='duracionEstimadaHoras']").first, "3")
        g.clic(m.get_by_text("Media", exact=True))
        g.clic(m.get_by_role("button", name="Guardar"))
        g.ver("Plan creado.")
        g.mover(p.get_by_text(re.compile(r"Faltan 2000 h")).first)
        g.menu("Activos")
        d = ficha_activo(g, "CMP-01")
        lectura = d.get_by_label("Nueva lectura (h)")
        lectura.scroll_into_view_if_needed()
        g.escribir(lectura, "5350")
        g.clic(d.get_by_role("button", name="Registrar"))
        g.ver("Lectura registrada", 2)
        cerrar_cajon(g)
        g.menu("Planes")
        elegir_activo_planes(g, "CMP-01")
        g.mover(p.get_by_text(re.compile(r"Faltan 1950 h")).first)
        g.pausa(2.5)

        g.escenario("Cambiar un plan no toca su orden ya generada", "HU-02-CA20")
        g.menu("Órdenes y carga")
        g.clic(p.get_by_role("button", name="Generar órdenes"))
        g.clic(boton_popconfirm(g, "Generar"))
        g.pausa(3)
        g.clic(g.modal().get_by_role("button", name="Entendido"))
        g.mover(fila(g, "CMP-01"))
        g.menu("Planes")
        elegir_activo_planes(g, "CMP-01")
        t = tarjeta(g, "Mantenimiento del compresor")
        g.clic(t.get_by_role("button", name="Editar"))
        m = g.modal()
        g.escribir(campo(m, "Descripción"), "Mantenimiento del compresor (revisión ampliada)")
        g.clic(m.get_by_text("Baja", exact=True))
        g.clic(m.get_by_role("button", name="Guardar"))
        g.pausa(2.5)
        g.menu("Órdenes y carga")
        g.mover(fila(g, "CMP-01"))
        g.pausa(3)

        g.escenario("Al cerrar la orden con una lectura, esa lectura es la nueva referencia del plan", "HU-02-CA16")
        ot = ot_de(g, "CMP-01")
        g.clic(p.get_by_role("button", name=f"Reajustar {ot}").first)
        m = g.modal()
        g.elegir(m.get_by_label("Técnico"), "", "Ana López")
        g.clic(m.get_by_role("button", name="Guardar"))
        g.pausa(2)
        g.salir()
        g.entrar("tecnico1")
        g.menu("Mis órdenes")
        g.clic(fila_tabla(g, "CMP-01"))
        p.wait_for_load_state("networkidle")
        g.clic(p.get_by_role("button", name="Iniciar"))
        p.wait_for_load_state("networkidle")
        g.clic(p.get_by_role("button", name="Iniciar ejecución"))
        g.pausa(1.2)
        botones = p.locator("li").filter(has=p.get_by_role("button", name="Hecho"))
        for i in range(botones.count()):
            g.clic(botones.nth(i).get_by_role("button", name="Hecho"))
            g.pausa(0.4)
        g.escribir(campo(p, "Tiempo empleado (minutos)"), "90")
        g.escribir(p.get_by_label("Lectura del contador (h)"), "5400")
        g.clic(p.get_by_role("button", name="Cerrar orden"))
        g.pausa(2.5)
        g.salir()
        g.entrar("planificador")
        g.menu("Planes")
        elegir_activo_planes(g, "CMP-01")
        g.mover(p.get_by_text(re.compile(r"referencia 5400 h")).first)
        g.pausa(2.5)

        g.escenario("Un técnico no puede crear, modificar ni desactivar planes ni checklists", "HU-02-CA12")
        g.salir()
        g.entrar("tecnico1")
        g.mover(p.locator(".ant-layout-sider .ant-menu"))
        g.ir("/planes")
        g.pausa(2.5)
        g.ir("/checklists")
        g.pausa(2.5)

        g.escenario("Otros roles no gestionan planes ni registran lecturas", "HU-02-CA21, CA22")
        g.salir()
        g.entrar("fiabilidad")
        g.mover(p.locator(".ant-layout-sider .ant-menu"))
        ficha_activo(g, "CMP-01")
        g.pausa(2.5)
        cerrar_cajon(g)


# --------------------------------------------------------------------------- HU-03


def fila(g, texto):
    return g.page.locator(".ant-table-tbody tr", has_text=texto).first


def boton_ot(g, texto):
    return fila(g, texto).get_by_role("button", name=re.compile(r"^OT-\d+$"))


def ot_de(g, texto):
    """Número de la OT («OT-n») de la fila que contiene `texto`."""
    return boton_ot(g, texto).inner_text().strip()


def a_la_semana_de(g, texto):
    """Los datos de ejemplo son relativos a hoy y la lista muestra una semana: si la fila no está en la
    semana visible, pasa a la siguiente (entre semana, con la fila a la vista, no hace nada)."""
    if g.page.locator(".ant-table-tbody tr", has_text=texto).count() == 0:
        g.clic(g.page.get_by_role("button", name="Semana siguiente"))
        g.pausa(1)


def ot_en_semana(g, texto):
    a_la_semana_de(g, texto)
    return ot_de(g, texto)


def esta_semana(g):
    g.clic(g.page.get_by_role("button", name="Esta semana"))
    g.pausa(0.8)


def plan_por_tiempo(g, codigo, descripcion, intervalo, fecha):
    """Crea un plan por tiempo desde «Planes» (activo, descripción, intervalo y fecha de inicio dd/mm/aaaa)."""
    p = g.page
    elegir_activo_planes(g, codigo)
    g.clic(p.get_by_role("button", name="Nuevo plan"))
    m = g.modal()
    g.escribir(campo(m, "Descripción"), descripcion)
    g.escribir(m.locator("[id$='intervalo']").first, str(intervalo))
    caja = campo(m, "Fecha de inicio")
    g.clic(caja)
    caja.fill(fecha)
    caja.press("Enter")
    g.escribir(m.locator("[id$='duracionEstimadaHoras']").first, "1")
    g.clic(m.get_by_text("Media", exact=True))
    g.clic(m.get_by_role("button", name="Guardar"))
    g.ver("Plan creado.")


def retirar_activo(g, codigo):
    """Como administrador: retira el activo desde su ficha (queda de baja)."""
    d = ficha_activo(g, codigo)
    g.clic(d.get_by_role("button", name="Retirar"))
    g.clic(boton_popconfirm(g, "Retirar"))
    g.pausa(1.5)
    cerrar_cajon(g)


def generar_ordenes(g):
    g.clic(g.page.get_by_role("button", name="Generar órdenes"))
    g.clic(boton_popconfirm(g, "Generar"))
    g.pausa(3)
    g.clic(g.modal().get_by_role("button", name="Entendido"))


def hu03():
    with Grabacion(
        "03-ordenes", "003 · Generación de órdenes de trabajo", "Generación automática de OT y reparto de la carga",
        "Planificador",
        "Como planificador quiero que <em>las órdenes preventivas se generen solas a partir de los planes</em> "
        "y poder reajustar la fecha y el técnico según la carga, para repartir el trabajo sin olvidar ninguna revisión.",
    ) as g:
        g.portada()
        p = g.page
        g.ir("/login")
        g.entrar("planificador")
        g.menu("Órdenes y carga")

        g.escenario("Carga semanal de cada técnico", "HU-03-CA6")
        g.mover(p.get_by_text("Ana López").first)
        g.mover(p.get_by_text("Carla Ruiz").first)
        g.pausa(1)

        g.escenario("Generar las órdenes: se asignan al técnico menos ocupado", "HU-03-CA1, CA2, CA5")
        g.clic(p.get_by_role("button", name="Generar órdenes"))
        g.clic(boton_popconfirm(g, "Generar"))
        g.pausa(3)
        g.clic(g.modal().get_by_role("button", name="Entendido"))
        a_la_semana_de(g, "PRN-01")
        g.mover(fila(g, "PRN-01"))
        esta_semana(g)
        g.mover(fila(g, "CMP-01"))

        g.escenario("Volver a generar no duplica órdenes", "HU-03-CA3, CA4")
        g.clic(p.get_by_role("button", name="Generar órdenes"))
        g.clic(boton_popconfirm(g, "Generar"))
        g.pausa(3)
        g.clic(g.modal().get_by_role("button", name="Entendido"))

        g.escenario("Detalle de la orden generada, con el checklist copiado del tipo", "HU-03-CA1")
        g.clic(boton_ot(g, "CMP-01"))
        g.pausa(3)
        cerrar_cajon(g)

        g.escenario("Reasignar viendo la ocupación: la carga se actualiza", "HU-03-CA7")
        ot = ot_de(g, "CMP-01")
        g.clic(p.get_by_role("button", name=f"Reajustar {ot}").first)
        m = g.modal()
        g.elegir(m.get_by_label("Técnico"), "", "Ana López")
        g.clic(m.get_by_role("button", name="Guardar"))
        g.pausa(2.5)

        g.escenario("Límites del reajuste: sin fechas pasadas y 40 h como máximo", "HU-03-CA10, CA18")
        ot = ot_en_semana(g, "PRN-01")
        g.clic(p.get_by_role("button", name=f"Reajustar {ot}").first)
        m = g.modal()
        g.clic(campo(m, "Fecha programada"))
        g.pausa(2.5)
        titulo = m.get_by_text(re.compile(r"^Reajustar OT-"))
        g.clic(titulo)
        g.escribir(m.get_by_label("Duración"), "50")
        g.clic(titulo)
        g.pausa(2)

        g.escenario("Aviso de sobrecarga al pasar de la capacidad semanal", "HU-03-CA9")
        g.escribir(m.get_by_label("Duración"), "38")
        g.clic(m.get_by_role("button", name="Guardar"))
        g.pausa(3.5)
        esta_semana(g)

        g.escenario("Vista semanal: la orden de PL-1 (D+3) está en la semana siguiente", "HU-03-CA6, CA8")
        g.clic(p.get_by_text("Semana", exact=True))
        g.pausa(2)
        g.clic(p.get_by_role("button", name="Semana siguiente"))
        g.pausa(1.5)
        g.clic(p.get_by_role("button", name="Esta semana"))
        g.clic(p.get_by_text("Lista", exact=True))
        g.pausa(0.8)

        g.escenario("Cancelar una orden exige un motivo", "HU-03-CA12, CA11")
        ot = ot_de(g, "CNV-01")
        g.clic(p.get_by_role("button", name=f"Cancelar {ot}").first)
        m = g.modal()
        g.clic(m.get_by_role("button", name="Cancelar la orden"))
        g.pausa(2)
        g.escribir(m.locator("textarea"), "Parada de línea por obras")
        g.clic(m.get_by_role("button", name="Cancelar la orden"))
        g.pausa(1.5)
        g.elegir(p.get_by_label("Filtrar por estado"), "", "Canceladas")
        g.pausa(2)
        g.elegir(p.get_by_label("Filtrar por estado"), "", "Abiertas (pendientes y en curso)")

        g.escenario("Una orden en curso no se puede reajustar", "HU-03 · casos límite")
        ot = ot_de(g, "CNV-02")
        g.mover(p.get_by_role("button", name=f"Reajustar {ot}").first)
        g.pausa(2.5)

        g.escenario("Órdenes pendientes de asignar", "HU-03-CA6")
        g.clic(p.get_by_role("switch", name="Solo sin asignar"))
        g.pausa(2.5)
        g.clic(p.get_by_role("switch", name="Solo sin asignar"))

        g.escenario("La prioridad de la orden queda fija aunque cambie la del plan", "HU-03-CA14")
        g.menu("Planes")
        elegir_activo_planes(g, "CMP-02")
        t = tarjeta(g, "Revisión del compresor")
        g.clic(t.get_by_role("button", name="Editar"))
        m = g.modal()
        g.clic(m.get_by_text("Alta", exact=True))
        g.clic(m.get_by_role("button", name="Guardar"))
        g.pausa(2.5)
        g.menu("Órdenes y carga")
        g.mover(p.locator(".ant-table-tbody tr", has_text="CMP-02").filter(has_text="Preventiva").first)
        g.pausa(3)

        g.escenario("Un activo de baja con un plan vencido: sus planes quedan en suspenso", "HU-03-CA21")
        g.menu("Planes")
        elegir_activo_planes(g, "PRN-02")
        t = tarjeta(g, "Revisión trimestral")
        g.clic(t.get_by_role("button", name="Editar"))
        m = g.modal()
        g.escribir(m.locator("[id$='intervalo']").first, "60")
        g.clic(m.get_by_role("button", name="Guardar"))
        g.ver("Vencido hace 10 días", 2)
        g.salir()
        g.entrar("admin")
        retirar_activo(g, "PRN-02")
        g.salir()
        g.entrar("planificador")
        g.menu("Planes")
        elegir_activo_planes(g, "PRN-02")
        g.ver("Suspendido", 2.5)

        g.escenario("Fronteras del horizonte: hoy + 7 días entra y una intervención vencida se programa hoy",
                    "HU-03-CA19, CA20, CA21")
        en_7 = (datetime.date.today() + datetime.timedelta(days=7)).strftime("%d/%m/%Y")
        hace_5 = (datetime.date.today() - datetime.timedelta(days=5)).strftime("%d/%m/%Y")
        plan_por_tiempo(g, "CNV-12", "Revisión de la cinta de virutas (hoy + 7 días)", 30, en_7)
        plan_por_tiempo(g, "CNV-14", "Inspección de la cinta (vencida hace 5 días)", 30, hace_5)
        g.menu("Órdenes y carga")
        generar_ordenes(g)
        a_la_semana_de(g, "CNV-12")
        g.mover(fila(g, "CNV-12"))
        esta_semana(g)
        g.mover(fila(g, "CNV-14"))
        g.pausa(3)

        g.escenario("Una lectura que acerca el plan al límite no genera la orden en ese momento", "HU-03-CA24")
        g.menu("Planes")
        elegir_activo_planes(g, "CNV-16")
        g.clic(p.get_by_role("button", name="Nuevo plan"))
        m = g.modal()
        g.escribir(campo(m, "Descripción"), "Revisión de la cinta cada 80 h")
        g.clic(m.get_by_text("Por horas de uso"))
        g.escribir(m.locator("[id$='intervalo']").first, "80")
        g.escribir(m.locator("[id$='duracionEstimadaHoras']").first, "1")
        g.clic(m.get_by_text("Media", exact=True))
        g.clic(m.get_by_role("button", name="Guardar"))
        g.ver("Plan creado.")
        g.menu("Activos")
        d = ficha_activo(g, "CNV-16")
        lectura = d.get_by_label("Nueva lectura (h)")
        lectura.scroll_into_view_if_needed()
        g.escribir(lectura, "50")
        g.clic(d.get_by_role("button", name="Registrar"))
        g.ver("Lectura registrada", 2)
        cerrar_cajon(g)
        g.menu("Órdenes y carga")
        g.pausa(3)

        g.escenario("La orden aparece, con fecha de hoy, en la siguiente generación", "HU-03-CA24")
        generar_ordenes(g)
        g.mover(fila(g, "CNV-16"))
        g.pausa(2.5)

        g.escenario("Con una orden pendiente, una lectura que agota las horas no genera una segunda", "HU-03-CA25")
        g.menu("Activos")
        d = ficha_activo(g, "CMP-01")
        lectura = d.get_by_label("Nueva lectura (h)")
        lectura.scroll_into_view_if_needed()
        g.escribir(lectura, "5400")
        g.clic(d.get_by_role("button", name="Registrar"))
        g.ver("Lectura registrada", 2)
        cerrar_cajon(g)
        g.menu("Órdenes y carga")
        generar_ordenes(g)
        g.mover(fila(g, "CMP-01"))
        g.pausa(3)

        g.escenario("Orden pendiente de un activo de baja: marcada, sin reajustes y sin contar en la carga",
                    "HU-03-CA22")
        g.salir()
        g.entrar("admin")
        retirar_activo(g, "PRN-01")
        g.salir()
        g.entrar("planificador")
        g.menu("Órdenes y carga")
        ot = ot_en_semana(g, "PRN-01")
        g.mover(fila(g, "PRN-01"))
        g.mover(p.get_by_role("button", name=f"Reajustar {ot}").first)
        g.pausa(3.5)

        g.escenario("Al reactivar el activo, la orden vuelve a contar en la carga y admite cambios", "HU-03-CA23")
        g.salir()
        g.entrar("admin")
        d = ficha_activo(g, "PRN-01", de_baja=True)
        g.clic(d.get_by_role("button", name="Reactivar"))
        g.pausa(2)
        cerrar_cajon(g)
        g.salir()
        g.entrar("planificador")
        g.menu("Órdenes y carga")
        ot = ot_en_semana(g, "PRN-01")
        g.clic(p.get_by_role("button", name=f"Reajustar {ot}").first)
        m = g.modal()
        g.elegir(m.get_by_label("Técnico"), "", "Carla Ruiz")
        g.clic(m.get_by_role("button", name="Guardar"))
        g.pausa(3)

        g.escenario("El técnico no gestiona órdenes ni carga", "HU-03-CA13")
        g.salir()
        g.entrar("tecnico1")
        g.mover(p.locator(".ant-layout-sider .ant-menu"))
        g.ir("/ordenes")
        g.pausa(2.5)


# --------------------------------------------------------------------------- HU-04
# Órdenes de los datos de ejemplo: OT-1 = OT-a (CNV-01, BAJA, hoy, tecnico1), OT-2 = OT-b (CMP-02,
# MEDIA, D−2, retrasada, tecnico1), OT-3 = OT-c (PRN-01, ALTA, D+2, tecnico1), OT-4 = OT-d (CNV-02,
# en curso, tecnico2), OT-6 = OT-f (correctiva de CNV-03, tecnico2); OT-7 está completada.


def fila_tabla(g, texto):
    return g.page.locator(".ant-table-tbody tr", has_text=texto).first


def hu04():
    with Grabacion(
        "04-mis-ordenes", "004 · Consulta de órdenes del técnico", "El técnico consulta sus órdenes",
        "Técnico de mantenimiento",
        "Como técnico quiero <em>ver mis órdenes de trabajo ordenadas por prioridad y con la ubicación del activo</em>, "
        "para saber qué hacer primero y dónde.",
    ) as g:
        g.portada()
        p = g.page
        g.ir("/login")
        g.entrar("tecnico1")
        g.menu("Mis órdenes")

        g.escenario("Lista ordenada por prioridad y, a igual prioridad, por fecha", "HU-04-CA1, CA2")
        for texto in ("Cambio de aceite", "Revisión del compresor", "Engrase semanal"):
            g.mover(fila_tabla(g, texto))
        g.pausa(1)

        g.escenario("Ubicación completa del activo: planta › línea · activo · ubicación", "HU-04-CA3")
        tabla = p.locator(".ant-table-content, .ant-table-body").first
        tabla.evaluate("e => e.scrollTo({left: e.scrollWidth, behavior: 'smooth'})")
        g.pausa(1)
        g.mover(fila_tabla(g, "Cambio de aceite").get_by_text("Planta Alicante").first)
        g.pausa(2.5)
        tabla.evaluate("e => e.scrollTo({left: 0, behavior: 'smooth'})")
        g.pausa(0.8)

        g.escenario("Orden retrasada", "HU-04-CA5")
        g.mover(fila_tabla(g, "Revisión del compresor").get_by_text("Retrasada").first)
        g.pausa(2)

        g.escenario("Filtros «Hoy» y «Esta semana»", "HU-04-CA6")
        g.clic(p.get_by_text("Hoy", exact=True))
        g.pausa(2.2)
        g.clic(p.get_by_text("Esta semana", exact=True))
        g.pausa(2.2)
        g.clic(p.get_by_text("Todas", exact=True))
        g.pausa(0.8)

        g.escenario("Detalle: checklist, repuestos del activo y ubicación", "HU-04-CA7")
        g.clic(fila_tabla(g, "Cambio de aceite"))
        p.wait_for_load_state("networkidle")
        g.pausa(1.5)
        p.mouse.wheel(0, 500)
        g.pausa(2)
        g.clic(p.get_by_role("button", name="Volver"))

        g.escenario("La orden de otro técnico no se muestra", "HU-04-CA9")
        g.ir("/mis-ordenes/4")
        g.pausa(2.5)

        g.escenario("Una orden cerrada ya no está disponible", "HU-04-CA4")
        g.ir("/mis-ordenes/7")
        g.pausa(2.5)

        g.escenario("Orden correctiva: sin checklist y con los datos de la avería", "HU-04-CA7")
        g.salir()
        g.entrar("tecnico2")
        g.menu("Mis órdenes")
        g.clic(fila_tabla(g, "AV-6"))
        p.wait_for_load_state("networkidle")
        g.pausa(1.5)
        p.mouse.wheel(0, 500)
        g.pausa(2)

        g.escenario("Sin órdenes asignadas", "HU-04-CA8")
        g.salir()
        g.entrar("tecnico3")
        g.menu("Mis órdenes")
        g.pausa(2.5)

        g.escenario("Solo los técnicos ven «Mis órdenes»", "HU-04-CA10")
        g.salir()
        g.entrar("planificador")
        g.mover(p.locator(".ant-layout-sider .ant-menu"))
        g.ir("/mis-ordenes")
        g.pausa(2.5)


# --------------------------------------------------------------------------- HU-05


def punto(g, texto):
    """Punto del checklist de la ejecución (el `li` con sus botones, no el del aviso de pendientes)."""
    return g.page.locator("li", has_text=texto).filter(has=g.page.get_by_role("button", name="Hecho")).first


def hu05():
    with Grabacion(
        "05-ejecucion", "005 · Registro de la ejecución", "El técnico registra la ejecución de una orden",
        "Técnico de mantenimiento",
        "Como técnico quiero <em>registrar el checklist, el tiempo empleado y los repuestos usados</em> al cerrar "
        "una orden, para dejar constancia del trabajo hecho.",
    ) as g:
        g.portada()
        p = g.page
        g.ir("/login")
        g.entrar("tecnico1")
        g.menu("Mis órdenes")

        g.escenario("Una orden pendiente solo se puede iniciar, no cerrar", "HU-05-CA14")
        g.clic(fila_tabla(g, "Engrase semanal"))
        p.wait_for_load_state("networkidle")
        g.clic(p.get_by_role("button", name="Iniciar"))
        p.wait_for_load_state("networkidle")
        g.pausa(2)

        g.escenario("Iniciar la orden: pasa a «en curso» con la hora de inicio", "HU-05-CA1")
        g.clic(p.get_by_role("button", name="Iniciar ejecución"))
        g.pausa(2.5)

        g.escenario("«No aplica» exige una observación y no vale en puntos críticos", "HU-05-CA4")
        g.mover(punto(g, "Revisar tensión de la correa").get_by_role("button", name="No aplica"))
        g.pausa(1.5)
        g.clic(punto(g, "Engrasar rodamientos").get_by_role("button", name="No aplica"))
        m = g.modal()
        g.mover(m.get_by_role("button", name="Guardar"))
        g.pausa(1.2)
        g.escribir(m.get_by_label("Observación"), "Rodamientos sellados de fábrica: no se engrasan.")
        g.clic(m.get_by_role("button", name="Guardar"))
        g.pausa(1.5)

        g.escenario("Con puntos críticos pendientes no se puede cerrar", "HU-05-CA3")
        tiempo = campo(p, "Tiempo empleado (minutos)")
        g.escribir(tiempo, "45")
        g.clic(p.get_by_role("button", name="Cerrar orden"))
        g.pausa(3)

        g.escenario("Repuestos: solo los del activo y con cantidad mayor que 0", "HU-05-CA6, CA7, CA8, CA9")
        g.elegir(p.get_by_label("Repuesto"), "", "GRS-EP2")
        g.escribir(p.get_by_label("Cantidad"), "0")
        g.clic(p.get_by_role("button", name="Añadir repuesto"))
        g.pausa(2)
        g.escribir(p.get_by_label("Cantidad"), "0.5")
        g.clic(p.get_by_role("button", name="Añadir repuesto"))
        g.pausa(1.5)
        g.elegir(p.get_by_label("Repuesto"), "", "RD-6204")
        g.escribir(p.get_by_label("Cantidad"), "2")
        g.clic(p.get_by_role("button", name="Añadir repuesto"))
        g.pausa(1.5)
        g.clic(p.locator("li, tr", has_text="RD-6204").get_by_role("button", name="Quitar").first)
        g.pausa(1.5)

        g.escenario("El tiempo empleado es obligatorio", "HU-05-CA5")
        for texto in ("Revisar tensión de la correa", "Comprobar paradas de emergencia"):
            g.clic(punto(g, texto).get_by_role("button", name="Hecho"))
            g.pausa(0.6)
        tiempo.fill("")
        g.clic(p.get_by_role("button", name="Cerrar orden"))
        g.pausa(2.2)

        g.escenario("Un tiempo excesivo pide confirmación", "HU-05 · clarify Q3")
        g.escribir(tiempo, "300")
        g.clic(p.get_by_role("button", name="Cerrar orden"))
        g.pausa(3)
        g.clic(p.get_by_role("button", name="Revisar"))
        g.pausa(0.6)

        g.escenario("Cierre correcto: la orden queda completada", "HU-05-CA2")
        g.escribir(tiempo, "50")
        g.escribir(campo(p, "Observaciones"), "Correa tensada y paradas de emergencia comprobadas.")
        g.clic(p.get_by_role("button", name="Cerrar orden"))
        g.pausa(3)

        g.escenario("El plan del activo avanza su próxima intervención", "HU-05-CA10")
        g.salir()
        g.entrar("planificador")
        g.menu("Planes")
        elegir_activo_planes(g, "CNV-01")
        g.mover(tarjeta(g, "Engrase semanal"))
        g.pausa(2.5)

        g.escenario("Una orden cerrada no se puede modificar", "HU-05-CA13")
        g.salir()
        g.entrar("tecnico1")
        g.ir("/ejecucion/ordenes/1")
        g.pausa(3)

        g.escenario("No se puede ejecutar la orden de otro técnico", "HU-05-CA12")
        g.ir("/ejecucion/ordenes/4")
        g.pausa(3)


# --------------------------------------------------------------------------- HU-06


def hu06():
    with Grabacion(
        "06-averias", "006 · Reporte de averías", "Reporte de averías y aviso urgente",
        "Técnico (también el planificador); avisos: planificador",
        "Como técnico quiero <em>reportar una avería con su gravedad</em>: siempre se crea una orden correctiva "
        "y, si es crítica, los planificadores reciben un aviso urgente.",
    ) as g:
        g.portada()
        p = g.page
        g.ir("/login")
        g.entrar("tecnico2")
        g.menu("Reportar avería")

        g.escenario("Datos obligatorios y fecha de detección no futura", "HU-06-CA3, CA4")
        g.clic(p.get_by_role("button", name="Reportar avería"))
        g.pausa(2)
        g.clic(campo(p, "Fecha y hora de detección"))
        g.pausa(2.5)
        p.keyboard.press("Escape")
        g.clic(p.get_by_text("Reportar avería", exact=True).first)

        g.escenario("Un activo de baja no se puede elegir", "HU-06-CA5")
        g.clic(campo(p, "Activo"))
        p.keyboard.type("PRN-0", delay=60)
        g.pausa(2.5)
        p.keyboard.press("Escape")

        g.escenario("Avería media: orden correctiva sin aviso urgente", "HU-06-CA1, CA2, CA9")
        g.elegir(campo(p, "Activo"), "CNV-02", "CNV-02")
        g.clic(p.get_by_text("Media", exact=True))
        g.escribir(campo(p, "Descripción"), "La cinta de secado se detiene a ratos y hace un ruido metálico.")
        g.clic(p.get_by_role("button", name="Reportar avería"))
        g.ver("Avería registrada", 3)

        g.escenario("Avería crítica: aviso urgente y correctiva con prioridad crítica", "HU-06-CA6")
        g.clic(p.get_by_role("button", name="Reportar otra avería"))
        g.elegir(campo(p, "Activo"), "PRN-02", "PRN-02")
        g.clic(p.get_by_text("Crítica", exact=True))
        g.escribir(campo(p, "Descripción"), "Fuga grave de aceite en el cilindro principal; prensa parada.")
        g.clic(p.get_by_role("button", name="Reportar avería"))
        g.ver("Avería crítica", 3)

        g.escenario("Mis averías: estado, gravedad y orden asociada", "HU-06-CA10")
        g.menu("Mis averías")
        g.pausa(3)

        g.escenario("El planificador ve el aviso y lo marca como leído", "HU-06-CA7, CA8")
        g.salir()
        g.entrar("planificador")
        g.menu("Avisos")
        g.pausa(2)
        tarjeta_aviso = p.locator(".ant-card", has_text="PRN-02").first
        g.clic(tarjeta_aviso.get_by_role("button", name="Marcar como leído"))
        g.pausa(2.5)

        g.escenario("Fiabilidad y administración no reportan averías ni ven avisos", "HU-06-CA11, CA12")
        g.salir()
        g.entrar("fiabilidad")
        g.mover(p.locator(".ant-layout-sider .ant-menu"))
        g.ir("/averias/nueva")
        g.pausa(2)
        g.ir("/avisos")
        g.pausa(2)
        g.salir()
        g.entrar("admin")
        g.rotulo("Administración: tampoco reporta averías ni ve avisos", "HU-06-CA11, CA12")
        g.mover(p.locator(".ant-layout-sider .ant-menu"))
        g.ir("/averias/nueva")
        g.pausa(2)
        g.ir("/avisos")
        g.pausa(2)


# --------------------------------------------------------------------------- HU-07


def buscar_historico(g, texto, codigo):
    caja = g.page.get_by_label("Buscar activo")
    g.escribir(caja, texto)
    g.pausa(0.8)
    g.page.locator(".ant-select-dropdown:visible .ant-select-item-option", has_text=codigo).first.click()
    g.page.wait_for_load_state("networkidle")
    g.pausa(1)


def intervencion(g, n):
    return g.page.locator('[aria-label^="Intervención "]').nth(n)


def hu07():
    with Grabacion(
        "07-historico", "007 · Histórico de intervenciones", "Histórico de intervenciones de un activo",
        "Planificador y responsable de fiabilidad",
        "Como planificador o responsable de fiabilidad quiero <em>consultar el histórico de intervenciones de un activo</em> "
        "con un resumen del periodo, para conocer su historial y decidir sobre él.",
    ) as g:
        g.portada()
        p = g.page
        g.ir("/login")
        g.entrar("planificador")
        g.menu("Histórico")

        g.escenario("El buscador incluye los activos dados de baja", "HU-07-CA17")
        caja = p.get_by_label("Buscar activo")
        g.escribir(caja, "PRN-0")
        g.pausa(2.5)

        g.escenario("Cabecera, resumen y línea de tiempo del activo", "HU-07-CA1, CA11, CA14")
        p.locator(".ant-select-dropdown:visible .ant-select-item-option", has_text="PRN-01").first.click()
        p.wait_for_load_state("networkidle")
        g.pausa(2)
        p.mouse.wheel(0, 450)
        g.pausa(2.5)

        g.escenario("Detalle de una preventiva: checklist con «no aplica», repuestos y observaciones", "HU-07-CA6")
        g.clic(intervencion(g, 1))
        g.pausa(3.5)
        cerrar_cajon(g)

        g.escenario("Una preventiva hecha por un técnico hoy inactivo", "HU-07-CA6")
        g.clic(intervencion(g, 4))
        g.pausa(3)
        cerrar_cajon(g)

        g.escenario("Correctiva con su avería de origen", "HU-07-CA7")
        g.clic(intervencion(g, 0))
        g.pausa(3.5)
        cerrar_cajon(g)

        g.escenario("Orden cancelada: en gris y con su motivo", "HU-07-CA2, CA21")
        g.clic(intervencion(g, 2))
        g.pausa(3)
        cerrar_cajon(g)

        g.escenario("Vista de tabla y filtros por tipo", "HU-07-CA8")
        g.clic(p.get_by_text("Tabla", exact=True))
        g.pausa(1.5)
        g.clic(p.get_by_text("Correctivas", exact=True))
        g.pausa(2)
        g.clic(p.get_by_text("Preventivas", exact=True))
        g.pausa(2)
        g.clic(p.get_by_text("Todas", exact=True))

        g.escenario("Filtro por fechas: un periodo futuro no tiene intervenciones", "HU-07-CA9, CA15")
        desde = p.get_by_placeholder("Desde")
        futuro = (datetime.date.today() + datetime.timedelta(days=30)).strftime("%d/%m/%Y")
        g.clic(desde)
        desde.fill(futuro)
        desde.press("Enter")
        g.clic(p.get_by_text("Histórico de intervenciones").first)
        g.pausa(1)
        g.mover(p.get_by_text("No hay intervenciones en ese periodo"))
        g.pausa(2.5)
        p.mouse.wheel(0, -900)

        g.escenario("Un activo con averías abiertas", "HU-07-CA3, CA20")
        g.ir("/historico")
        buscar_historico(g, "CMP-02", "CMP-02")
        g.pausa(3)

        g.escenario("Un activo dado de baja conserva su histórico", "HU-07-CA5")
        g.ir("/historico")
        buscar_historico(g, "PRN-03", "PRN-03")
        g.pausa(3)

        g.escenario("Un año de historia: prensa de la Planta Valencia", "HU-07-CA1, CA11")
        g.ir("/historico")
        buscar_historico(g, "PRN-11", "PRN-11")
        g.pausa(1.5)
        p.mouse.wheel(0, 450)
        g.pausa(2.5)

        g.escenario("Desde la ficha del activo, «Ver histórico»", "HU-07-CA19, CA12")
        g.salir()
        g.entrar("fiabilidad")
        d = ficha_activo(g, "PRN-01")
        g.clic(d.get_by_role("link", name=re.compile("histórico", re.I)).or_(d.get_by_role("button", name=re.compile("histórico", re.I))).first)
        p.wait_for_load_state("networkidle")
        g.pausa(3)

        g.escenario("El técnico y el administrador no ven el histórico", "HU-07-CA13")
        g.salir()
        g.entrar("tecnico1")
        g.mover(p.locator(".ant-layout-sider .ant-menu"))
        g.ir("/historico")
        g.pausa(2.5)


# --------------------------------------------------------------------------- HU-08


def hu08():
    with Grabacion(
        "08-indicadores", "008 · Indicadores de fiabilidad", "Indicadores MTBF y MTTR por activo y por línea",
        "Responsable de fiabilidad (también el planificador)",
        "Como responsable de fiabilidad quiero <em>ver el MTBF y el MTTR de cada activo y de cada línea</em>, "
        "para detectar los equipos y las líneas menos fiables.",
    ) as g:
        g.portada()
        p = g.page
        g.ir("/login")
        g.entrar("fiabilidad")
        g.menu("Indicadores")

        g.escenario("MTBF y MTTR por activo en los últimos 12 meses", "HU-08-CA1, CA2")
        g.pausa(1.5)
        g.elegir(p.get_by_role("combobox", name="Planta"), "", "Planta Alicante")
        g.mover(fila_tabla(g, "PRN-01"))
        g.pausa(2.5)

        g.escenario("Activo sin fallos y activo con averías abiertas", "HU-08-CA3, CA4")
        g.mover(fila_tabla(g, "CNV-02"))
        g.pausa(1.5)
        g.mover(fila_tabla(g, "CMP-02"))
        g.pausa(2)

        g.escenario("Filtrar por planta: Planta Valencia", "HU-08-CA10")
        p.mouse.wheel(0, -2000)
        g.elegir(p.get_by_role("combobox", name="Planta"), "", "Planta Valencia")
        g.pausa(2)

        g.escenario("Ordenar por MTBF: primero el que más falla", "HU-08-CA5")
        g.clic(p.locator("th", has_text="MTBF").first)
        g.pausa(3)

        g.escenario("Indicadores por línea y desglose de sus activos", "HU-08-CA6, CA7")
        g.clic(p.get_by_role("tab", name="Por línea"))
        g.pausa(2)
        g.clic(fila_tabla(g, "Mecanizado").locator("button").first)
        g.pausa(3)

        g.escenario("Cambiar el periodo recalcula las cifras", "HU-08-CA8")
        g.clic(p.get_by_role("button", name="Últimos 30 días"))
        g.pausa(3)
        g.clic(p.get_by_role("button", name="Últimos 12 meses"))
        g.pausa(1.5)

        g.escenario("El periodo no puede acabar en el futuro", "HU-08-CA9")
        g.clic(p.locator(".ant-picker-range").first)
        g.pausa(3)
        p.keyboard.press("Escape")

        g.escenario("El planificador también los ve; el técnico no", "HU-08-CA11, CA12")
        g.salir()
        g.entrar("planificador")
        g.menu("Indicadores")
        g.pausa(1.5)
        g.salir()
        g.entrar("tecnico1")
        g.ir("/indicadores")
        g.pausa(2.5)


# --------------------------------------------------------------------------- Flujo completo
# Versión en pantalla del recorrido A (y del B8) de memoria/recorridos/recorrido_integracion.py.
# Con los datos recién cargados, «Generar órdenes» crea la OT de PL-4 (CMP-01) y la asigna a
# Carla Ruiz (tecnico3), la técnica menos ocupada.


def ejecutar_y_cerrar(g, minutos, observaciones):
    """En la página de ejecución: iniciar, marcar todo como hecho y cerrar."""
    p = g.page
    g.clic(p.get_by_role("button", name="Iniciar ejecución"))
    g.pausa(1.2)
    botones = p.locator("li").filter(has=p.get_by_role("button", name="Hecho"))
    for i in range(botones.count()):
        g.clic(botones.nth(i).get_by_role("button", name="Hecho"))
        g.pausa(0.4)
    g.escribir(campo(p, "Tiempo empleado (minutos)"), str(minutos))
    g.escribir(campo(p, "Observaciones"), observaciones)
    g.clic(p.get_by_role("button", name="Cerrar orden"))
    g.pausa(2.5)


def flujo():
    with Grabacion(
        "09-flujo", "Recorrido integrado · las 8 historias", "Flujo completo: de la generación al indicador",
        "Planificador, técnico, responsable de fiabilidad y administrador",
        "Un mismo activo recorre las ocho historias: <em>se genera su orden preventiva, el técnico la ejecuta, "
        "reporta una avería crítica, se repara</em> y el histórico y los indicadores lo reflejan. "
        "Al final, un caso de error, permiso y estado con un activo dado de baja.",
    ) as g:
        g.portada(6)
        p = g.page
        g.ir("/login")
        g.entrar("planificador")

        g.escenario("El planificador genera las órdenes y la de CMP-01 se asigna a Carla", "HU-03")
        g.menu("Órdenes y carga")
        g.clic(p.get_by_role("button", name="Generar órdenes"))
        g.clic(boton_popconfirm(g, "Generar"))
        g.pausa(2.5)
        g.clic(g.modal().get_by_role("button", name="Entendido"))
        g.mover(fila(g, "CMP-01"))
        g.pausa(1.5)

        g.escenario("La técnica ve la orden en «Mis órdenes», con prioridad y ubicación", "HU-04")
        g.salir()
        g.entrar("tecnico3")
        g.menu("Mis órdenes")
        g.pausa(1.5)
        g.clic(fila_tabla(g, "Mantenimiento del compresor"))
        p.wait_for_load_state("networkidle")
        g.pausa(2)

        g.escenario("La ejecuta: checklist, tiempo y cierre; el plan por horas se actualiza", "HU-05 (con HU-02)")
        g.clic(p.get_by_role("button", name="Iniciar"))
        p.wait_for_load_state("networkidle")
        ejecutar_y_cerrar(g, 45, "Condensados purgados y filtro limpio.")

        g.escenario("Reporta una avería CRÍTICA del mismo activo: aviso urgente y activo en avería", "HU-06 (con HU-01)")
        g.menu("Reportar avería")
        g.elegir(campo(p, "Activo"), "CMP-01", "CMP-01")
        g.clic(p.get_by_text("Crítica", exact=True))
        g.escribir(campo(p, "Descripción"), "El compresor se para por alta temperatura del aceite.")
        # Detectada hace 2 h (el turno de mañana): así el MTTR del final no sale 0,0 h.
        ahora = datetime.datetime.now()
        deteccion = max(ahora - datetime.timedelta(hours=2), ahora.replace(hour=0, minute=5))
        det = campo(p, "Fecha y hora de detección")
        g.clic(det)
        det.fill(deteccion.strftime("%d/%m/%Y %H:%M"))
        g.pausa(0.8)
        g.clic(p.locator(".ant-picker-ok button").filter(visible=True).first)
        g.pausa(1)
        g.clic(p.get_by_role("button", name="Reportar avería"))
        g.ver("Avería crítica", 3)

        g.escenario("El planificador recibe el aviso y asigna la correctiva", "HU-06, HU-03")
        g.salir()
        g.entrar("planificador")
        g.menu("Avisos")
        g.pausa(1.2)
        g.clic(p.locator(".ant-card", has_text="CMP-01").first.get_by_role("button", name="Marcar como leído"))
        g.pausa(1.5)
        g.menu("Órdenes y carga")
        ot = ot_de(g, "CMP-01")
        g.clic(p.get_by_role("button", name=f"Reajustar {ot}").first)
        m = g.modal()
        g.elegir(m.get_by_label("Técnico"), "", "Carla Ruiz")
        g.clic(m.get_by_role("button", name="Guardar"))
        g.pausa(2)

        g.escenario("La correctiva sale la primera; al cerrarla, avería resuelta y activo operativo", "HU-04, HU-05, HU-06")
        g.salir()
        g.entrar("tecnico3")
        g.menu("Mis órdenes")
        g.pausa(2)
        g.clic(fila_tabla(g, "temperatura"))
        p.wait_for_load_state("networkidle")
        g.pausa(1.2)
        g.clic(p.get_by_role("button", name="Iniciar"))
        p.wait_for_load_state("networkidle")
        ejecutar_y_cerrar(g, 70, "Sustituido el termostato del circuito de aceite.")
        ficha_activo(g, "CMP-01")
        g.pausa(2.5)
        cerrar_cajon(g)

        g.escenario("El histórico muestra las dos intervenciones y la avería ya cerrada", "HU-07")
        g.salir()
        g.entrar("planificador")
        g.menu("Histórico")
        buscar_historico(g, "CMP-01", "CMP-01")
        p.mouse.wheel(0, 450)
        g.pausa(3)

        g.escenario("Los indicadores cuentan el fallo nuevo y su tiempo de reparación", "HU-08")
        g.salir()
        g.entrar("fiabilidad")
        g.menu("Indicadores")
        g.elegir(p.get_by_role("combobox", name="Planta"), "", "Planta Alicante")
        g.mover(fila_tabla(g, "CMP-01"))
        g.pausa(3)

        g.escenario("Error, permiso y estado: activo de baja con una orden pendiente", "HU-01 → HU-03, HU-04, HU-05")
        g.salir()
        g.entrar("admin")
        d = ficha_activo(g, "CNV-01")
        g.clic(d.get_by_role("button", name="Retirar"))
        g.clic(boton_popconfirm(g, "Retirar"))
        g.pausa(2)
        g.salir()
        g.entrar("tecnico1")
        g.menu("Mis órdenes")
        g.clic(fila_tabla(g, "Engrase semanal"))
        p.wait_for_load_state("networkidle")
        g.mover(p.get_by_role("button", name="Iniciar"))
        g.pausa(2.5)
        g.salir()
        g.entrar("planificador")
        g.menu("Órdenes y carga")
        ot = ot_de(g, "CNV-01")
        g.mover(p.get_by_role("button", name=f"Reajustar {ot}").first)
        g.pausa(1.5)
        g.clic(p.get_by_role("button", name=f"Cancelar {ot}").first)
        m = g.modal()
        g.escribir(m.locator("textarea"), "Activo retirado: se cancela la revisión.")
        g.clic(m.get_by_role("button", name="Cancelar la orden"))
        g.pausa(2.5)


# --------------------------------------------------------------------------- Vídeo corto (~18 s)
# Cuatro tramos (HU-03, HU-04, HU-05 y HU-07) del mismo recorrido. Los inicios de sesión quedan
# fuera de los tramos y `montar.py` solo conserva lo que hay entre `clip` y `fin_clip`.


def corto():
    with Grabacion(
        "corto", "Vídeo corto", "SI-12 en 18 segundos", "Planificador y técnico",
        "Cuatro historias seguidas: generar órdenes, consultarlas, ejecutarlas y verlas en el histórico.",
        lento=60,
    ) as g:
        p = g.page
        g.ir("/login")
        g.entrar("planificador")
        g.menu("Órdenes y carga")
        g.pausa(0.8)

        g.clip("Se generan las órdenes preventivas", "HU-03 · Generación de OT")
        p.get_by_role("button", name="Generar órdenes").click()
        g.pausa(0.5)
        boton_popconfirm(g, "Generar").click()
        g.pausa(3.2)
        g.fin_clip()
        g.modal().get_by_role("button", name="Entendido").click()

        g.salir()
        g.entrar("tecnico3")
        g.menu("Mis órdenes")
        g.pausa(0.5)
        g.clip("La técnica ve su orden con prioridad y ubicación", "HU-04 · Mis órdenes")
        g.pausa(1.8)
        g.mover(fila_tabla(g, "Mantenimiento del compresor"))
        fila_tabla(g, "Mantenimiento del compresor").click()
        p.wait_for_load_state("networkidle")
        g.pausa(1.6)
        g.fin_clip()
        p.get_by_role("button", name="Iniciar").click()
        p.wait_for_load_state("networkidle")
        g.pausa(0.6)

        g.clip("Ejecuta el checklist y cierra la orden", "HU-05 · Registro de la ejecución")
        p.get_by_role("button", name="Iniciar ejecución").click()
        g.pausa(0.6)
        botones = p.locator("li").filter(has=p.get_by_role("button", name="Hecho"))
        for i in range(botones.count()):
            botones.nth(i).get_by_role("button", name="Hecho").click()
            g.pausa(0.25)
        campo(p, "Tiempo empleado (minutos)").fill("45")
        p.get_by_role("button", name="Cerrar orden").click()
        g.pausa(3.0)
        g.fin_clip()

        g.salir()
        g.entrar("planificador")
        g.menu("Histórico")
        caja = p.get_by_label("Buscar activo")
        caja.fill("CMP-01")
        g.pausa(0.8)
        g.clip("La intervención ya está en el histórico del activo", "HU-07 · Histórico")
        p.locator(".ant-select-dropdown:visible .ant-select-item-option", has_text="CMP-01").first.click()
        p.wait_for_load_state("networkidle")
        g.pausa(1)
        p.mouse.wheel(0, 450)
        g.pausa(3.0)
        g.fin_clip()
