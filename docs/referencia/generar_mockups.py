"""
Genera las imagenes de referencia (mockups de diseno) de la app Gastos de Cuidado.

Las imagenes son ilustraciones del diseno de cada pantalla, hechas con Pillow,
para documentar la UI en el README y el repositorio. No son capturas de un emulador.

Uso:
    python docs/referencia/generar_mockups.py

Salida: docs/imagenes/*.png
"""
import math
import os

from PIL import Image, ImageDraw, ImageFilter, ImageFont

AQUI = os.path.dirname(os.path.abspath(__file__))
SALIDA = os.path.normpath(os.path.join(AQUI, "..", "imagenes"))
os.makedirs(SALIDA, exist_ok=True)

S = 2
W, H = 390, 844

# Paleta Material 3 (semilla #00695C)
BG = (247, 250, 248)
SURF = (255, 255, 255)
BORDER = (226, 233, 230)
ON_SURF = (25, 28, 27)
MUTED = (63, 73, 70)
PRIMARY = (0, 105, 92)
ON_PRIMARY = (255, 255, 255)
PC = (178, 223, 219)
ON_PC = (0, 37, 26)
SURFV = (218, 229, 225)
ON_SURFV = (63, 73, 70)
OUTLINE = (111, 121, 118)
SOFT = (224, 242, 241)
TERT = (122, 89, 0)
ERR = (186, 26, 26)
ERR_SOFT = (255, 218, 214)

FONT_DIRS = [
    r"C:\Windows\Fonts",
    "/usr/share/fonts/truetype/dejavu",
    "/usr/share/fonts/truetype/liberation",
    "/Library/Fonts",
]
FONT_FILES = {
    "regular": [("segoeui.ttf", None), ("DejaVuSans.ttf", None), ("LiberationSans-Regular.ttf", None), ("arial.ttf", None)],
    "semi": [("seguisb.ttf", None), ("DejaVuSans-Bold.ttf", None), ("LiberationSans-Bold.ttf", None), ("arialbd.ttf", None)],
    "bold": [("segoeuib.ttf", None), ("DejaVuSans-Bold.ttf", None), ("LiberationSans-Bold.ttf", None), ("arialbd.ttf", None)],
}
_font_cache = {}


def ruta_fuente(clase):
    for carpeta in FONT_DIRS:
        if not os.path.isdir(carpeta):
            continue
        for nombre, _ in FONT_FILES[clase]:
            ruta = os.path.join(carpeta, nombre)
            if os.path.isfile(ruta):
                return ruta
    return None


def F(clase, tam):
    clave = (clase, tam)
    if clave not in _font_cache:
        ruta = ruta_fuente(clase)
        _font_cache[clave] = ImageFont.truetype(ruta, p(tam)) if ruta else ImageFont.load_default()
    return _font_cache[clave]


def p(v):
    return int(round(v * S))


def nueva():
    img = Image.new("RGB", (p(W), p(H)), BG)
    return img, ImageDraw.Draw(img)


def rr(d, x0, y0, x1, y1, r, fill=None, outline=None, width=1):
    d.rounded_rectangle(
        (p(x0), p(y0), p(x1), p(y1)),
        radius=p(r),
        fill=fill,
        outline=outline,
        width=p(width) if outline else 0,
    )


def linea(d, puntos, color, ancho=2):
    d.line([(p(x), p(y)) for x, y in puntos], fill=color, width=max(1, p(ancho)), joint="curve")


def circulo(d, cx, cy, r, fill=None, outline=None, width=1):
    d.ellipse(
        (p(cx - r), p(cy - r), p(cx + r), p(cy + r)),
        fill=fill,
        outline=outline,
        width=p(width) if outline else 0,
    )


def t(d, x, y, texto, fuente, color, anchor="la"):
    d.text((p(x), p(y)), texto, font=fuente, fill=color, anchor=anchor)


# ----------------------------------------------------------------------------
# Iconos dibujados con primitivas
# ----------------------------------------------------------------------------

def ic_gear(d, cx, cy, r, c, grosor=2.4):
    for k in range(8):
        a = math.radians(k * 45)
        linea(d, [(cx + math.cos(a) * r * 0.78, cy + math.sin(a) * r * 0.78),
                  (cx + math.cos(a) * r * 1.22, cy + math.sin(a) * r * 1.22)], c, grosor)
    circulo(d, cx, cy, r * 0.82, outline=c, width=grosor)
    circulo(d, cx, cy, r * 0.3, outline=c, width=grosor)


def ic_back(d, cx, cy, c, grosor=2.2):
    linea(d, [(cx + 4, cy - 7), (cx - 3, cy), (cx + 4, cy + 7)], c, grosor)
    linea(d, [(cx - 3, cy), (cx + 8, cy)], c, grosor)


def ic_chevron(d, cx, cy, c, direccion="down", grosor=2.2):
    if direccion == "down":
        linea(d, [(cx - 6, cy - 3), (cx, cy + 3), (cx + 6, cy - 3)], c, grosor)
    elif direccion == "left":
        linea(d, [(cx + 3, cy - 6), (cx - 3, cy), (cx + 3, cy + 6)], c, grosor)
    else:
        linea(d, [(cx - 3, cy - 6), (cx + 3, cy), (cx - 3, cy + 6)], c, grosor)


def ic_plus(d, cx, cy, r, c, grosor=2.4):
    linea(d, [(cx - r, cy), (cx + r, cy)], c, grosor)
    linea(d, [(cx, cy - r), (cx, cy + r)], c, grosor)


def ic_calendar(d, cx, cy, c, grosor=1.8):
    rr(d, cx - 8, cy - 6, cx + 8, cy + 8, 2.5, outline=c, width=grosor)
    linea(d, [(cx - 8, cy - 1.5), (cx + 8, cy - 1.5)], c, grosor - 0.4)
    linea(d, [(cx - 4, cy - 10), (cx - 4, cy - 5)], c, grosor)
    linea(d, [(cx + 4, cy - 10), (cx + 4, cy - 5)], c, grosor)
    for dx in (-4, 0, 4):
        circulo(d, cx + dx, cy + 3.5, 1.1, fill=c)


def ic_camera(d, cx, cy, c, grosor=1.9, escala=1.0):
    k = escala
    rr(d, cx - 11 * k, cy - 6 * k, cx + 11 * k, cy + 8 * k, 3 * k, outline=c, width=grosor)
    rr(d, cx - 4.5 * k, cy - 10 * k, cx + 3.5 * k, cy - 5.5 * k, 2 * k, fill=c)
    circulo(d, cx, cy + 1 * k, 3.8 * k, outline=c, width=grosor)
    circulo(d, cx + 7 * k, cy - 2.5 * k, 1 * k, fill=c)


def ic_gallery(d, cx, cy, c, grosor=1.8):
    rr(d, cx - 10, cy - 8, cx + 10, cy + 8, 3, outline=c, width=grosor)
    linea(d, [(cx - 7, cy + 4.5), (cx - 2, cy - 1), (cx + 2, cy + 3), (cx + 5, cy + 0.5), (cx + 8, cy + 4.5)], c, grosor)
    circulo(d, cx + 5, cy - 4, 1.6, fill=c)


def ic_search(d, cx, cy, c, grosor=2.0):
    circulo(d, cx - 2, cy - 2, 6, outline=c, width=grosor)
    linea(d, [(cx + 2.4, cy + 2.4), (cx + 8, cy + 8)], c, grosor + 0.3)


def ic_edit(d, cx, cy, c, grosor=2.2):
    linea(d, [(cx - 6, cy + 6), (cx + 5, cy - 5)], c, grosor + 0.6)
    linea(d, [(cx + 2, cy - 7.5), (cx + 6, cy - 3.5)], c, grosor)
    linea(d, [(cx - 7.5, cy + 7.5), (cx - 4.5, cy + 6.5)], c, grosor - 0.6)


def ic_trash(d, cx, cy, c, grosor=1.8):
    linea(d, [(cx - 8, cy - 5.5), (cx + 8, cy - 5.5)], c, grosor)
    linea(d, [(cx - 3, cy - 8.5), (cx + 3, cy - 8.5)], c, grosor)
    linea(d, [(cx - 6, cy - 5.5), (cx - 5, cy + 8), (cx + 5, cy + 8), (cx + 6, cy - 5.5)], c, grosor)
    linea(d, [(cx - 2, cy - 2), (cx - 2, cy + 4.5)], c, grosor - 0.3)
    linea(d, [(cx + 2, cy - 2), (cx + 2, cy + 4.5)], c, grosor - 0.3)


def ic_arrow_tray(d, cx, cy, c, arriba=False, grosor=2.1):
    signo = -1 if arriba else 1
    linea(d, [(cx, cy - 8 * signo), (cx, cy + 4 * signo)], c, grosor)
    linea(d, [(cx - 4.5, cy + 0.5 * signo), (cx, cy + 5 * signo), (cx + 4.5, cy + 0.5 * signo)], c, grosor)
    linea(d, [(cx - 8.5, cy + 4), (cx - 8.5, cy + 8.5), (cx + 8.5, cy + 8.5), (cx + 8.5, cy + 4)], c, grosor)


def ic_share(d, cx, cy, c):
    circulo(d, cx + 5.5, cy - 6, 2.7, fill=c)
    circulo(d, cx - 6, cy, 2.7, fill=c)
    circulo(d, cx + 5.5, cy + 6, 2.7, fill=c)
    linea(d, [(cx + 3.5, cy - 4.5), (cx - 4, cy - 1.2)], c, 1.8)
    linea(d, [(cx + 3.5, cy + 4.5), (cx - 4, cy + 1.2)], c, 1.8)


def ic_pdf(d, cx, cy, c):
    rr(d, cx - 7, cy - 9, cx + 7, cy + 9, 2, outline=c, width=1.8)
    linea(d, [(cx - 3.5, cy - 4), (cx + 3.5, cy - 4)], c, 1.6)
    linea(d, [(cx - 3.5, cy), (cx + 3.5, cy)], c, 1.6)
    linea(d, [(cx - 3.5, cy + 4), (cx + 1.5, cy + 4)], c, 1.6)


# ----------------------------------------------------------------------------
# Piezas comunes
# ----------------------------------------------------------------------------

def barra_estado(d):
    t(d, 26, 15, "9:41", F("semi", 13), ON_SURF, "lm")
    for i, alto in enumerate([4, 6, 8, 10]):
        rr(d, 298 + i * 5, 20 - alto, 301 + i * 5, 20, 1, fill=ON_SURF)
    # wifi
    circulo(d, 330, 17.5, 1.5, fill=ON_SURF)
    d.arc((p(325), p(10.5), p(335), p(20.5)), 225, 315, fill=ON_SURF, width=p(1.5))
    d.arc((p(322), p(7.5), p(338), p(23.5)), 228, 312, fill=ON_SURF, width=p(1.5))
    # bateria
    rr(d, 345, 9.5, 365, 19.5, 3, outline=ON_SURF, width=1.3)
    rr(d, 347.5, 12, 358, 17, 1.2, fill=ON_SURF)
    rr(d, 366, 12.5, 368, 16.5, 1, fill=ON_SURF)


def barra_gestos(d):
    rr(d, 138, 831, 252, 835, 2, fill=ON_SURF)


def barra_superior(d, titulo, atras=True, campana=False, tam=19):
    if atras:
        ic_back(d, 30, 66, ON_SURF)
        t(d, 56, 67, titulo, F("semi", tam), ON_SURF, "lm")
    else:
        t(d, W / 2, 67, titulo, F("bold", tam), ON_SURF, "mm")


def miniatura_baucher(d, x, y, tam, tinte, acento=PRIMARY):
    rr(d, x, y, x + tam, y + tam, 11, fill=tinte)
    x0 = x + tam * 0.27
    x1 = x + tam * 0.73
    y0 = y + tam * 0.12
    y1 = y + tam * 0.88
    rr(d, x0, y0, x1, y1, 2.5, fill=(255, 253, 247), outline=(228, 224, 212), width=1)
    linea(d, [(x0 + 4, y0 + 8), (x1 - 7, y0 + 8)], acento, 2)
    for i, frac in enumerate([0.92, 0.6, 0.82, 0.48]):
        yy = y0 + 15 + i * 5.5
        linea(d, [(x0 + 4, yy), (x0 + 4 + (x1 - x0 - 8) * frac, yy)], (198, 202, 197), 1.5)
    linea(d, [(x1 - 15, y1 - 7), (x1 - 4, y1 - 7)], acento, 2)


def fila_gasto(d, y, cat, sub, desc, monto, tinte, acento=PRIMARY, x0=16, x1=374, alto=82):
    rr(d, x0, y, x1, y + alto, 18, fill=SURF, outline=BORDER, width=1)
    miniatura_baucher(d, x0 + 12, y + 13, alto - 26, tinte, acento)
    tx = x0 + 12 + (alto - 26) + 12
    t(d, tx, y + 21, cat, F("semi", 14.5), ON_SURF, "lm")
    t(d, tx, y + 41, sub, F("regular", 11.5), MUTED, "lm")
    t(d, tx, y + 59, desc, F("regular", 11.5), MUTED, "lm")
    t(d, x1 - 14, y + alto / 2, monto, F("bold", 15), PRIMARY, "rm")


def campo(d, x0, y0, x1, y1, etiqueta=None, texto="", icono=None, flecha=False, foco=False, gris=False, r=12):
    contorno = PRIMARY if foco else (201, 211, 208)
    rr(d, x0, y0, x1, y1, r, fill=SURF, outline=contorno, width=2 if foco else 1.2)
    if etiqueta:
        ancho = d.textlength(etiqueta, font=F("regular", 11.5)) / S
        rr(d, x0 + 10, y0 - 7, x0 + 10 + ancho + 10, y0 + 7, 3, fill=BG)
        t(d, x0 + 15, y0, etiqueta, F("regular", 11.5), PRIMARY if foco else MUTED, "lm")
    tx = x0 + 14
    if icono == "cal":
        ic_calendar(d, x0 + 24, (y0 + y1) / 2, MUTED)
        tx = x0 + 42
    elif icono == "search":
        ic_search(d, x0 + 22, (y0 + y1) / 2, MUTED)
        tx = x0 + 40
    color = OUTLINE if gris else ON_SURF
    t(d, tx, (y0 + y1) / 2, texto, F("regular", 15), color, "lm")
    if flecha:
        ic_chevron(d, x1 - 20, (y0 + y1) / 2, MUTED)


def etiqueta(d, x, y, texto):
    t(d, x, y, texto, F("regular", 11.5), MUTED, "lm")


# ----------------------------------------------------------------------------
# Pantallas
# ----------------------------------------------------------------------------

def pantalla_inicio():
    img, d = nueva()
    barra_estado(d)
    t(d, W / 2 - 8, 67, "Gastos de cuidado", F("bold", 19.5), ON_SURF, "mm")
    ic_gear(d, 352, 67, 8.5, ON_SURF)

    # Tarjeta de total del mes
    rr(d, 16, 104, 374, 216, 24, fill=PC)
    t(d, 38, 133, "Total de Diciembre 2026", F("regular", 14.5), ON_PC, "lm")
    t(d, 38, 177, "$248.75", F("bold", 37), ON_PC, "lm")
    # mini grafico decorativo
    for i, h in enumerate([14, 22, 18, 30, 24, 36]):
        rr(d, 292 + i * 12, 190 - h, 299 + i * 12, 190, 3, fill=(120, 185, 178))

    # Botones
    rr(d, 16, 232, 190, 274, 16, fill=PRIMARY)
    t(d, 103, 254, "Ver todos los gastos", F("semi", 13.5), ON_PRIMARY, "mm")
    rr(d, 200, 232, 374, 274, 16, fill=SURF, outline=OUTLINE, width=1.2)
    t(d, 287, 254, "Reportes", F("semi", 13.5), PRIMARY, "mm")

    t(d, 16, 308, "Últimos gastos", F("semi", 19), ON_SURF, "lm")

    filas = [
        ("Medicinas", "15/12/2026 · Mamá", "Ibuprofeno 400 mg", "$12.50", SOFT, PRIMARY),
        ("Consulta médica", "14/12/2026 · Papá", "Control cardiología", "$45.00", (219, 231, 252), (38, 78, 150)),
        ("Alimentación", "12/12/2026 · Ambos", "Mercado semanal", "$38.25", (255, 241, 214), (140, 95, 0)),
        ("Transporte", "10/12/2026 · Mamá", "Taxi a la clínica", "$8.00", (240, 226, 244), (110, 55, 125)),
    ]
    y = 330
    for cat, sub, desc, monto, tinte, acento in filas:
        fila_gasto(d, y, cat, sub, desc, monto, tinte, acento)
        y += 92

    # FAB
    rr(d, 200, 757, 376, 815, 29, fill=(228, 236, 233))
    rr(d, 196, 752, 374, 811, 29, fill=PRIMARY)
    ic_plus(d, 226, 781.5, 8, ON_PRIMARY, 2.6)
    t(d, 244, 781.5, "Registrar gasto", F("bold", 14.5), ON_PRIMARY, "lm")
    barra_gestos(d)
    return img


def pantalla_registrar():
    img, d = nueva()
    barra_estado(d)
    barra_superior(d, "Registrar gasto")

    etiqueta(d, 16, 112, "Foto del bauché (opcional)")
    rr(d, 16, 126, 374, 286, 18, fill=SURFV)
    circulo(d, 195, 190, 28, fill=(236, 243, 240))
    ic_camera(d, 195, 191, MUTED, 2.0, 1.15)
    t(d, 195, 240, "Sin foto todavía", F("regular", 14), ON_SURFV, "mm")
    t(d, 195, 260, "Toma una foto del bauché o elige una de la galería", F("regular", 11.5), MUTED, "mm")

    # Botones de foto
    rr(d, 16, 300, 190, 342, 15, fill=SURF, outline=OUTLINE, width=1.2)
    ic_camera(d, 52, 321, PRIMARY, 1.7, 0.9)
    t(d, 70, 321, "Tomar foto", F("semi", 13.5), PRIMARY, "lm")
    rr(d, 200, 300, 374, 342, 15, fill=SURF, outline=OUTLINE, width=1.2)
    ic_gallery(d, 240, 321, PRIMARY)
    t(d, 258, 321, "Galería", F("semi", 13.5), PRIMARY, "lm")

    # Monto (enfocado)
    campo(d, 16, 368, 374, 424, "Monto (USD)", "", foco=True)
    t(d, 32, 396, "$", F("regular", 17), MUTED, "lm")
    t(d, 50, 396, "12.50", F("regular", 17), ON_SURF, "lm")

    # Fecha
    etiqueta(d, 16, 449, "Fecha")
    rr(d, 16, 462, 374, 504, 12, fill=SURF, outline=(201, 211, 208), width=1.2)
    ic_calendar(d, 38, 483, MUTED)
    t(d, 56, 483, "Fecha: 31/12/2026", F("regular", 15), ON_SURF, "lm")

    # Categoria
    etiqueta(d, 16, 526, "Categoría")
    campo(d, 16, 540, 374, 582, None, "Medicinas", flecha=True)

    # Perfil
    etiqueta(d, 16, 604, "Padre / madre")
    campo(d, 16, 618, 374, 660, None, "Mamá", flecha=True)

    # Descripcion
    campo(d, 16, 688, 374, 742, "Descripción (opcional)", "", r=14)
    t(d, 30, 715, "Ibuprofeno 400 mg", F("regular", 15), ON_SURF, "lm")

    # Barra inferior con boton Guardar
    rr(d, 0, 760, W, 844, 0, fill=SURF)
    linea(d, [(0, 760), (W, 760)], BORDER, 1)
    rr(d, 16, 774, 374, 818, 16, fill=PRIMARY)
    t(d, 195, 796, "Guardar", F("bold", 15), ON_PRIMARY, "mm")
    barra_gestos(d)
    return img


def pantalla_lista():
    img, d = nueva()
    barra_estado(d)
    barra_superior(d, "Todos los gastos")

    rr(d, 16, 102, 374, 146, 14, fill=SURF, outline=(201, 211, 208), width=1.2)
    ic_search(d, 36, 124, MUTED)
    t(d, 54, 124, "Buscar en la descripción...", F("regular", 14), OUTLINE, "lm")

    # Filtros fila 1
    etiqueta(d, 16, 169, "Fecha")
    campo(d, 16, 182, 190, 222, None, "Este mes", flecha=True)
    etiqueta(d, 202, 169, "Categoría")
    campo(d, 202, 182, 374, 222, None, "Todas", flecha=True)

    # Filtros fila 2
    etiqueta(d, 16, 245, "Padre / madre")
    campo(d, 16, 258, 300, 298, None, "Todos", flecha=True)
    t(d, 332, 278, "Limpiar", F("semi", 13.5), PRIMARY, "mm")

    # Total filtrado
    linea(d, [(16, 320), (374, 320)], BORDER, 1)
    t(d, 16, 340, "Total filtrado:", F("regular", 14), MUTED, "lm")
    t(d, 374, 340, "$68.25", F("bold", 17), PRIMARY, "rm")

    filas = [
        ("Medicinas", "15/12/2026 · Mamá", "Ibuprofeno 400 mg", "$12.50", SOFT, PRIMARY),
        ("Consulta médica", "14/12/2026 · Papá", "Control cardiología", "$45.00", (219, 231, 252), (38, 78, 150)),
        ("Transporte", "10/12/2026 · Mamá", "Taxi a la clínica", "$8.00", (240, 226, 244), (110, 55, 125)),
        ("Alimentación", "03/12/2026 · Ambos", "Pan y leche", "$2.75", (255, 241, 214), (140, 95, 0)),
    ]
    y = 362
    for cat, sub, desc, monto, tinte, acento in filas:
        fila_gasto(d, y, cat, sub, desc, monto, tinte, acento, alto=82)
        y += 92
    barra_gestos(d)
    return img


def bloque_barras(d, x0, y0, x1, titulo, items, color, paso=36, etiqueta_valor=True):
    alto = 58 + paso * len(items) + 8
    rr(d, x0, y0, x1, y0 + alto, 20, fill=SURF, outline=BORDER, width=1)
    t(d, x0 + 16, y0 + 24, titulo, F("semi", 15.5), ON_SURF, "lm")
    maximo = max(v for _, v in items) if items else 1
    ancho_total = (x1 - x0) - 32
    for i, (nombre, valor) in enumerate(items):
        yf = y0 + 44 + i * paso
        t(d, x0 + 16, yf + 6, nombre, F("regular", 12.5), ON_SURF, "lm")
        if etiqueta_valor:
            desde = f"${valor:,.2f}"
            t(d, x1 - 16, yf + 6, desde, F("bold", 12.5), PRIMARY, "rm")
        rr(d, x0 + 16, yf + 17, x0 + 16 + ancho_total, yf + 24, 3.5, fill=SURFV)
        rr(d, x0 + 16, yf + 17, x0 + 16 + max(8, ancho_total * valor / maximo), yf + 24, 3.5, fill=color)
    return y0 + alto


def pantalla_reportes():
    img, d = nueva()
    barra_estado(d)
    barra_superior(d, "Reportes")

    # Selector de mes
    rr(d, 16, 102, 374, 154, 16, fill=SURF, outline=BORDER, width=1)
    ic_chevron(d, 38, 128, PRIMARY, "left")
    t(d, 195, 128, "Diciembre 2026", F("bold", 16), ON_SURF, "mm")
    ic_chevron(d, 352, 128, PRIMARY, "right")
    t(d, 372, 176, "Ir al mes actual", F("semi", 13), PRIMARY, "rm")

    # Tarjeta total
    rr(d, 16, 194, 374, 302, 24, fill=PC)
    t(d, 38, 222, "Total de Diciembre 2026", F("regular", 14.5), ON_PC, "lm")
    t(d, 38, 258, "$248.75", F("bold", 34), ON_PC, "lm")
    t(d, 38, 286, "9 gastos registrados", F("regular", 12.5), ON_PC, "lm")

    fin = bloque_barras(
        d, 16, 318, 374, "Total por categoría",
        [("Medicinas", 86.40), ("Consulta médica", 60.00), ("Servicios y otros", 56.60), ("Alimentación", 45.75)],
        PRIMARY, paso=31,
    )
    fin = bloque_barras(
        d, 16, fin + 10, 374, "Total por padre / madre",
        [("Mamá", 112.40), ("Papá", 86.25), ("Ambos", 50.10)],
        TERT, paso=31,
    )

    # Botones
    y_pdf = max(fin + 14, 700)
    rr(d, 16, y_pdf, 374, y_pdf + 40, 16, fill=PRIMARY)
    ic_pdf(d, 104, y_pdf + 20, ON_PRIMARY)
    t(d, 120, y_pdf + 20, "Exportar reporte a PDF", F("bold", 13.5), ON_PRIMARY, "lm")
    rr(d, 16, y_pdf + 48, 374, y_pdf + 88, 16, fill=SURF, outline=OUTLINE, width=1.2)
    ic_share(d, 138, y_pdf + 68, PRIMARY)
    t(d, 154, y_pdf + 68, "Compartir resumen", F("semi", 13.5), PRIMARY, "lm")
    barra_gestos(d)
    return img


def fila_gestion(d, y, nombre, x_izq=32, x_der=358, con_papelera=True):
    t(d, x_izq, y, nombre, F("regular", 14.5), ON_SURF, "lm")
    if con_papelera:
        ic_trash(d, x_der - 14, y, (200, 60, 55), 1.7)
        ic_edit(d, x_der - 52, y, PRIMARY, 1.9)
    else:
        ic_edit(d, x_der - 14, y, PRIMARY, 1.9)


def pantalla_configuracion():
    img, d = nueva()
    barra_estado(d)
    barra_superior(d, "Configuración y respaldo", tam=18.5)

    # Categorias
    rr(d, 16, 100, 374, 298, 20, fill=SURF, outline=BORDER, width=1)
    t(d, 32, 127, "Categorías", F("semi", 15.5), ON_SURF, "lm")
    t(d, 360, 127, "+ Agregar", F("semi", 13), PRIMARY, "rm")
    cats = ["Medicinas", "Consulta médica", "Exámenes / laboratorio", "Alimentación", "Transporte"]
    for i, n in enumerate(cats):
        yy = 157 + i * 27
        fila_gestion(d, yy, n)
        if i < len(cats) - 1:
            linea(d, [(48, yy + 13.5), (344, yy + 13.5)], (236, 241, 239), 1)

    # Perfiles
    rr(d, 16, 310, 374, 442, 20, fill=SURF, outline=BORDER, width=1)
    t(d, 32, 337, "Padre / madre", F("semi", 15.5), ON_SURF, "lm")
    t(d, 360, 337, "+ Agregar", F("semi", 13), PRIMARY, "rm")
    for i, n in enumerate(["Papá", "Mamá", "Ambos"]):
        yy = 367 + i * 27
        fila_gestion(d, yy, n)
        if i < 2:
            linea(d, [(48, yy + 13.5), (344, yy + 13.5)], (236, 241, 239), 1)

    # Respaldo
    rr(d, 16, 454, 374, 702, 20, fill=SURF, outline=BORDER, width=1)
    t(d, 32, 481, "Respaldo", F("semi", 15.5), ON_SURF, "lm")
    t(d, 32, 503, "Archivo .zip con la base de datos, las fotos de", F("regular", 11.5), MUTED, "lm")
    t(d, 32, 519, "bauchers y un manifest.json de verificación.", F("regular", 11.5), MUTED, "lm")
    rr(d, 32, 536, 358, 576, 15, fill=PRIMARY)
    ic_arrow_tray(d, 76, 556, ON_PRIMARY, arriba=False)
    t(d, 94, 556, "Exportar respaldo (.zip)", F("bold", 13.5), ON_PRIMARY, "lm")
    rr(d, 32, 584, 358, 620, 15, fill=SURF, outline=OUTLINE, width=1.2)
    ic_share(d, 88, 602, PRIMARY)
    t(d, 106, 602, "Compartir respaldo", F("semi", 13.5), PRIMARY, "lm")
    rr(d, 32, 628, 358, 664, 15, fill=SURF, outline=OUTLINE, width=1.2)
    ic_arrow_tray(d, 88, 646, PRIMARY, arriba=True)
    t(d, 106, 646, "Importar respaldo (.zip)", F("semi", 13.5), PRIMARY, "lm")

    # Borrar datos
    rr(d, 16, 714, 374, 802, 20, fill=SURF, outline=BORDER, width=1)
    t(d, 32, 738, "Datos", F("semi", 15.5), ON_SURF, "lm")
    rr(d, 32, 754, 358, 790, 14, fill=SURF, outline=(220, 120, 114), width=1.2)
    ic_trash(d, 92, 772, ERR, 1.7)
    t(d, 108, 772, "Borrar todos los datos", F("semi", 13.5), ERR, "lm")
    barra_gestos(d)
    return img


# ----------------------------------------------------------------------------
# Portada (banner para el README)
# ----------------------------------------------------------------------------

def con_sombra(img, radio, blur=18, offset=(0, 18), opacidad=90):
    sombra = Image.new("RGBA", img.size, (0, 0, 0, 0))
    sd = ImageDraw.Draw(sombra)
    sd.rounded_rectangle((0, 0, img.size[0] - 1, img.size[1] - 1), radius=radio, fill=(0, 45, 40, opacidad))
    sombra = sombra.filter(ImageFilter.GaussianBlur(blur))
    base = Image.new("RGBA", (img.size[0] + 160, img.size[1] + 160), (0, 0, 0, 0))
    base.paste(sombra, (80 + offset[0], 80 + offset[1]), sombra)
    base.paste(img, (80, 80), img)
    return base


_font_hero = {}


def FH(clase, tam):
    """Fuente sin escalar (para el banner, que no usa la escala S de las pantallas)."""
    clave = (clase, tam)
    if clave not in _font_hero:
        ruta = ruta_fuente(clase)
        _font_hero[clave] = ImageFont.truetype(ruta, tam) if ruta else ImageFont.load_default()
    return _font_hero[clave]


def portada():
    AW, AH = 1600, 900
    fondo = Image.new("RGB", (AW, AH), BG)
    grad = Image.new("RGB", (AW, AH), (224, 242, 241))
    # degradado vertical suave
    for yy in range(AH):
        f = yy / (AH - 1)
        c = tuple(int(a + (b - a) * f) for a, b in zip((215, 238, 236), (247, 250, 248)))
        ImageDraw.Draw(grad).line([(0, yy), (AW, yy)], fill=c)
    fondo.paste(grad)
    d = ImageDraw.Draw(fondo, "RGBA")

    # circulos decorativos
    d.ellipse((980, -260, 1760, 520), fill=(0, 105, 92, 22))
    d.ellipse((-220, 560, 420, 1200), fill=(0, 105, 92, 18))
    d.ellipse((1120, 520, 1680, 1080), fill=(255, 255, 255, 90))

    # Texto
    f_pill = FH("semi", 19)
    ancho_pill = int(d.textlength("Android · Kotlin · Jetpack Compose", font=f_pill)) + 44
    # El banner usa coordenadas reales (sin la escala S), por eso se dibuja con rounded_rectangle directo.
    d.rounded_rectangle((76, 128, 76 + ancho_pill, 174), radius=23, fill=(255, 255, 255, 190), outline=(0, 105, 92, 70), width=2)
    d.text((98, 151), "Android · Kotlin · Jetpack Compose", font=f_pill, fill=PRIMARY, anchor="lm")

    d.text((74, 224), "Gastos de", font=FH("bold", 86), fill=(0, 52, 45), anchor="la")
    d.text((74, 318), "Cuidado", font=FH("bold", 86), fill=PRIMARY, anchor="la")
    d.text((80, 456), "Registra los gastos del cuidado de tu adulto mayor", font=FH("regular", 25), fill=MUTED, anchor="la")
    d.text((80, 494), "con foto del bauché, monto, fecha, categoría y perfil.", font=FH("regular", 25), fill=MUTED, anchor="la")
    d.text((80, 532), "Reportes en PDF y respaldo .zip, 100 % sin internet.", font=FH("semi", 25), fill=PRIMARY, anchor="la")

    # Chips de caracteristicas
    chips = ["100 % offline", "Respaldo .zip", "Reportes PDF"]
    x = 80
    for chip in chips:
        f_chip = FH("semi", 19)
        ancho = int(d.textlength(chip, font=f_chip)) + 44
        d.rounded_rectangle((x, 598, x + ancho, 642), radius=22, fill=(255, 255, 255, 215), outline=(0, 105, 92, 80), width=2)
        d.text((x + ancho // 2, 620), chip, font=f_chip, fill=PRIMARY, anchor="mm")
        x += ancho + 14

    d.text((80, 846), "github.com/3DmakerLad/gastos-adulto-mayor", font=FH("regular", 21), fill=OUTLINE, anchor="lm")

    # Tres telefonos
    pantallas = [pantalla_inicio(), pantalla_registrar(), pantalla_reportes()]
    pw, ph = 264, 571
    xs = [748, 1030, 1312]
    ys = [186, 150, 186]
    for pantalla, x, y in zip(pantallas, xs, ys):
        marco = Image.new("RGBA", (pw + 20, ph + 20), (0, 0, 0, 0))
        md = ImageDraw.Draw(marco)
        md.rounded_rectangle((0, 0, pw + 19, ph + 19), radius=42, fill=(24, 28, 27, 255))
        md.rounded_rectangle((3, 3, pw + 16, ph + 16), radius=39, outline=(60, 68, 66, 255), width=2)
        mini = pantalla.resize((pw, ph), Image.LANCZOS)
        mascara = Image.new("L", (pw, ph), 0)
        ImageDraw.Draw(mascara).rounded_rectangle((0, 0, pw - 1, ph - 1), radius=32, fill=255)
        marco.paste(mini, (10, 10), mascara)
        # muesca superior
        md.rounded_rectangle((pw / 2 - 32 + 10, 16, pw / 2 + 32 + 10, 34), radius=9, fill=(24, 28, 27, 255))
        con = con_sombra(marco, 42, blur=22, offset=(0, 22), opacidad=110)
        fondo.paste(con, (x - 80, y - 80), con)

    return fondo


def main():
    pantallas = {
        "01_inicio": pantalla_inicio,
        "02_registrar_gasto": pantalla_registrar,
        "03_lista_gastos": pantalla_lista,
        "04_reportes": pantalla_reportes,
        "05_configuracion_respaldo": pantalla_configuracion,
    }
    for nombre, fn in pantallas.items():
        ruta = os.path.join(SALIDA, nombre + ".png")
        fn().save(ruta, optimize=True)
        print("Generada:", ruta)
    ruta_portada = os.path.join(SALIDA, "portada.png")
    portada().save(ruta_portada, optimize=True)
    print("Generada:", ruta_portada)


if __name__ == "__main__":
    main()
