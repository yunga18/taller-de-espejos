# Taller de espejos

Simulador web para diseñar espejos grabados (arenado) con luz LED trasera y preparar el vinilo para el plotter de corte.

## Qué hace

1. **Cortar:** elige la forma del espejo (círculo, óvalo, cuadrado, rectángulo, redondeado, arco o forma libre) y sus medidas en centímetros. Muestra el área y el perímetro (referencia para la tira LED).
2. **Diseño:** combina capas de fotos, textos y adornos. Importa JPG, PNG, SVG, AI (compatible con PDF), PDF y DXF.
   - **Adornos:** mandala, rayos deco, rama floral, mariposa, colibrí, pájaros, hoja tropical, helecho, ballena, delfín, peces, tortuga, cascada, olas, burbujas, flor de loto, taza de café, rama de olivo y espigas.
   - **Texto:** más de 30 tipografías de Google Fonts o tu propia fuente (.ttf, .otf, .woff); recto, en arco o siguiendo el borde del espejo.
   - **Márgenes:** bordes decorativos que siguen la forma (línea, doble línea, franja arenada, puntos, perlas, guiones, ondas, trenza, festón, rombos, enredadera, florecitas, estrellas, corazones, escalonado). Se pueden combinar varios.
3. **LED:** simula la retroiluminación con colores, efectos (fijo, respirar, parpadeo, latido, arcoíris), brillo, reflejo de luz hacia abajo y halo. Cambia la pared (pintura, ladrillo, madera, azulejo, piedra, concreto, papel tapiz o una foto tuya) y la luz del cuarto.
4. **Plotter:** exporta SVG o PDF a tamaño real (cm), con curvas Bézier, opción espejada para pegar el vinilo por la cara trasera, contorno del vidrio en rojo y la opción «Solo el diseño» para ahorrar vinilo (con marcas de alineación).
5. **Vitral:** plantillas de vitral (sol, rosetón, diamantes, ondas Tiffany, mosaico, flor, mariposa, árbol de la vida, estrella, art déco) con paletas de color, vista iluminada y descarga de la plantilla numerada en PDF o SVG, a tamaño real o dividida en hojas A4.

Vistas: espejo, vidrio y vinilo. Zoom con la rueda del ratón, pellizco o los botones.

## Uso

Abre `index.html` en el navegador o visita la página publicada con GitHub Pages. No necesita servidor ni instalación.

Al cortar, revisa que la escala sea 100 %.

## App para celular

La página se puede instalar como app (PWA): en Android toca «Instalar app» o, en Chrome, menú ⋮ → «Instalar aplicación»; en iPhone, Safari → Compartir → «Agregar a inicio». Se abre a pantalla completa con la barra de pasos abajo y funciona sin internet.

- `manifest.webmanifest`: nombre, colores e íconos de la app.
- `sw.js`: guarda la app en el teléfono para usarla sin conexión. Cambia `VERSION` al publicar cambios grandes.
- `icons/`: ícono de la app (SVG y PNG).

**Reflejo real:** en la vista Espejo, el botón de cámara muestra tu reflejo con la cámara frontal dentro del espejo, con el grabado y la luz LED encima. La imagen no se guarda ni se envía a ningún lado.

Para probar en local usa un servidor (`python -m http.server 8000`), porque con `file://` no cargan el lector de PDF ni el modo app.

## Créditos

La lectura de archivos PDF y AI usa [PDF.js](https://mozilla.github.io/pdf.js/) de Mozilla (licencia Apache 2.0, ver `LICENSE-pdfjs.txt`).

## APK de Android

La carpeta `android/` tiene una app nativa mínima que lleva la página dentro (funciona sin internet). Las descargas se guardan en *Descargas › Taller de espejos* y se pueden compartir.

Compilar (requiere JDK 17+ y el SDK de Android):

```bash
cd android
TALLER_KEYSTORE=/ruta/taller-de-espejos.keystore TALLER_KEYSTORE_PASS=... ./gradlew assembleRelease
```

El APK queda en `android/app/build/outputs/apk/release/app-release.apk`. Guarda la llave (`.keystore`) y su contraseña: sin ellas no se puede actualizar la app instalada. La llave nunca va al repositorio.
