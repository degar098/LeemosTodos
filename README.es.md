<p align="center">
  <img src="design/icono-app/play_store_512.png" width="120" alt="Ícono de LeemosTodos">
</p>

<h1 align="center">LeemosTodos</h1>

<p align="center">
  <b>Una sola app de Android para leer todos tus documentos: sin anuncios, sin cuentas, sin internet y sin que nada salga de tu teléfono.</b><br>
  <a href="README.md">Read in English</a>
</p>

<p align="center">
  <img src="docs/screenshots/library.jpg" width="200" alt="Biblioteca">
  <img src="docs/screenshots/reader.jpg" width="200" alt="Lector de libros">
  <img src="docs/screenshots/pages.jpg" width="200" alt="Visor de páginas">
</p>

LeemosTodos es un lector para todos los formatos que tengo en el teléfono: libros, cómics, manga y documentos de oficina. Antes también incluía un gestor de archivos; esa parte ahora es su propia app, **Gestionando**, para que LeemosTodos siga siendo un lector enfocado que no necesita permisos de almacenamiento. Está hecho de forma nativa en Kotlin y Jetpack Compose, con un estilo pixel art propio.

## Funciones

**Lee 9 formatos**

| Formato | Cómo se muestra |
|---|---|
| PDF | Visor de páginas (`PdfRenderer` de Android) |
| EPUB, FB2 | Lector de libros adaptable ([Readium](https://github.com/readium/kotlin-toolkit)) |
| DOCX | Se convierte a EPUB 3 y se lee como libro |
| PPTX | Motor propio de diapositivas sobre `Canvas` |
| XLSX | Visor de hojas de cálculo con pestañas y formatos de número |
| CBR, CBZ | Visor de cómics y manga ([libarchive](https://github.com/zhanghai/libarchive-android)) |
| TXT | Lector de texto que detecta la codificación sola |

**Lectura**
- Página por página deslizando o desplazamiento continuo (se recuerda por formato), modo manga de derecha a izquierda, zoom con pellizco y doble toque.
- Barra de páginas con miniatura de la página a la que apuntas.
- Modo noche para PDF y cómics: oscurece el papel sin perder los colores de las imágenes.
- Libros: letra hasta 250 %, temas, índice y posición guardada por documento.
- Marcadores en todos los formatos; resaltados en cuatro colores con notas en EPUB, FB2 y DOCX.
- Búsqueda dentro de EPUB, FB2, DOCX y TXT sin distinguir mayúsculas ni acentos, con resultado anterior y siguiente.
- Pasar página con los botones de volumen (opcional) y pantalla encendida mientras lees.
- Al terminar un PDF o cómic, continuar con el siguiente tomo de la misma carpeta.
- Definir palabras con tu app de diccionario y guardar las que te gusten, con su frase, en "Mis palabras" (exportables a CSV).

**Biblioteca**
- Agrega todas las carpetas que quieras con el selector de carpetas de Android, cada una con su categoría (manga, cómics, libros, artículos, documentos o una propia), como tarjetas en el inicio de la biblioteca.
- La categoría decide cómo se abren sus archivos: el manga de derecha a izquierda, los cómics página por página y los artículos con desplazamiento continuo; si lo cambias en el lector, cambia para toda la categoría.
- Portadas de todos los formatos, fila de "Seguir leyendo" y recientes con su avance.
- Búsqueda por nombre en todas las carpetas, sin distinguir acentos ni orden de las palabras.
- Widget de "Seguir leyendo" para la pantalla de inicio que se adapta a su tamaño, con un ajuste de privacidad para ocultar los títulos o todo.

**Interfaz**
- 7 idiomas: español, inglés, alemán, francés, italiano, chino y japonés.
- Más de 60 íconos pixel art dibujados en cuadrículas de 16×16 y convertidos a vectores de Compose.
- Paletas propias clara ("papel") y oscura ("noche") y 6 fuentes para la interfaz.

## Por dentro

Algunas de las partes que más disfruté construir:

- **PPTX sin motor externo.** El visor lee el paquete OOXML y dibuja cada diapositiva en un `Canvas`: herencia diapositiva → diseño → patrón para los marcadores, colores y rellenos del tema, degradados, rellenos de imagen, formas libres, SmartArt (desde su dibujo ya calculado) y gráficas (barras, líneas, áreas, pastel, anillo y dispersión) a partir de los valores guardados en el archivo.
- **DOCX y FB2 a EPUB 3.** Se convierten en el teléfono y se abren con Readium, así tienen paginación, búsqueda, resaltados y marcadores. Las imágenes se copian en partes al EPUB para no llenar la memoria con documentos llenos de fotos.
- **Dibujo de páginas cuidando la memoria.** Bitmaps de hardware, cachés LRU calculadas según la memoria disponible, más resolución solo con zoom, lectura por partes de TXT muy grandes, CBZ, DOCX, XLSX y PPTX leídos en su lugar y una caché con límite de tamaño para los CBR extraídos.
- **Sin permisos de almacenamiento.** La biblioteca es una carpeta que el usuario autoriza con el selector del sistema (Storage Access Framework). Para leer los formatos basados en zip sin rutas de archivo, un lector de zip pequeño y de solo lectura (`ChannelZip`) trabaja sobre el `FileChannel` del descriptor del documento: lecturas por posición, ZIP64, entradas guardadas y comprimidas, y uso seguro desde varios hilos.
- **Búsqueda sin acentos** que "pliega" cada letra sin cambiar el largo del texto, para marcar el resultado exacto en el original.
- **Base de datos Room con migraciones**, para que las funciones nuevas (como las anotaciones) nunca borren el avance de lectura.
- **Un widget de inicio escrito como Compose.** Jetpack Glance con diseños según el tamaño (un cuadro de 2×2, una fila de portadas, una lista), portadas reducidas por debajo del límite de imágenes del launcher, actualizaciones agrupadas para que hojear un cómic no lo redibuje en cada página, y una entrada interna que solo abre documentos que ya están en los recientes.

## Tecnologías

- Kotlin 2.2, Jetpack Compose (Material 3), Navigation Compose
- Corrutinas y Flow, ViewModels, inyección de dependencias manual
- Room 2.8 (KSP)
- Readium Kotlin Toolkit 3.3 (navigator, streamer, shared)
- libarchive-android 1.1.6
- Jetpack Glance 1.1 (widget de inicio), Core SplashScreen
- Android Gradle Plugin 9, `minSdk` 26, `targetSdk` 36, desugaring de bibliotecas de Java

## Estructura del proyecto

```
app/src/main/java/dev/edgardeleonortega/leemostodos/
├── data/          # Un paquete por formato y tarea
│   ├── pdf/  comic/  epub/  fb2/  book/      # Lectores y escritor de EPUB
│   ├── office/docx|xlsx|pptx/                # Lectura y dibujo de OOXML
│   ├── storage/  index/  cover/              # Acceso a carpetas, lector zip, índice, portadas
│   └── local/  settings/                     # Base de datos Room y preferencias
├── domain/model/  # Modelos compartidos por todas las capas
├── i18n/          # Cambio de idioma dentro de la app
├── widget/        # Widget de inicio "Seguir leyendo" (Glance)
└── ui/            # Pantallas en Compose
    ├── main/  library/  search/  settings/  words/
    ├── reader/paged|book|txt|sheet/
    └── theme/  icons/
```

## Compilar

1. Clona el repositorio y ábrelo en una versión reciente de Android Studio (AGP 9 necesita JDK 17 o más nuevo).
2. Deja que Gradle sincronice y ejecuta la configuración `app` en un teléfono o emulador con Android 8.0 o más nuevo.

## Permisos

Ninguno para tus archivos. LeemosTodos solo ve la carpeta de biblioteca que eliges en el selector de carpetas de Android (y los documentos que abres con ella desde otra app), y puedes cambiarla o quitarle el acceso cuando quieras. Tampoco pide acceso a internet.

LeemosTodos no tiene anuncios, analíticas ni cuentas. El avance de lectura, los marcadores, los resaltados y los ajustes se guardan solo en el teléfono.

## Descarga

Muy pronto en Google Play.

## Créditos

- [Readium Kotlin Toolkit](https://github.com/readium/kotlin-toolkit): licencia BSD de 3 cláusulas
- [libarchive-android](https://github.com/zhanghai/libarchive-android): licencia Apache 2.0
- Fuentes Anta, Pixelify Sans, Silkscreen, VT323 y Jacquard 12: SIL Open Font License (ver `app/src/main/assets/licenses/`)

## Licencia

Copyright 2026 Edgar De León Ortega.
Publicado bajo la [licencia Apache 2.0](LICENSE).

## Autor

**Edgar De León Ortega**: [github.com/degar098](https://github.com/degar098)
