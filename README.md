# WEMWEM

**Audio-Visual Memory Sculptor**

WemWem es un instrumento artístico experimental para Android. La cámara alimenta una memoria circular y el sonido decide cómo se reconstruye, fragmenta y erosiona el pasado visual.

## Prototipo 0.1

- Captura continua mediante CameraX.
- Memoria visual circular de baja resolución.
- Audio en tiempo real mediante `AudioRecord`.
- RMS, FFT, graves, medios, agudos, ataques, energía, beat y duración del silencio.
- Modos iniciales:
  - `TEMPORAL SLICE`
  - `MEMORY SCULPTURE`
  - `MEMORY DECAY`
- Botones de volumen para cambiar de modo.
- Doble toque para congelar.
- Arrastre horizontal para intensidad.
- Arrastre vertical para persistencia.
- Pinza para profundidad de memoria.
- Agitar el teléfono para vaciar la memoria.
- GitHub Actions genera una APK de depuración instalable.

## Arquitectura

```text
camera/   captura y conversión de fotogramas
audio/    análisis sonoro en tiempo real
memory/   buffer temporal y metadatos
sensor/   interacción mediante movimiento
ui/       composición y controles
model/    modos artísticos
```

La versión 0.1 usa Android Canvas como prueba visual. La captura, el análisis sonoro y la memoria ya están desacoplados para sustituir el render por OpenGL ES y GLSL en la siguiente fase.

## Usarlo como repositorio

Consulta [`REPOSITORY_MODE.md`](REPOSITORY_MODE.md) para crear el repositorio en GitHub, subirlo desde Termux y descargar la APK desde Actions.

## Hoja de ruta

1. Render OpenGL ES 3.2 y shaders GLSL.
2. Historial de texturas en GPU.
3. Feedback acumulativo y desplazamiento por FFT.
4. Optical flow y metadatos de movimiento.
5. Capas temporales configurables.
6. Exportación PNG y MP4.
7. Proyectos `.wemwem`.

## Error 301

La revisión 0.1.1 incluye `termux-repair-301.sh`. Este script corrige automáticamente una URL antigua o redirigida de GitHub usando el usuario real de la sesión de `gh`.
