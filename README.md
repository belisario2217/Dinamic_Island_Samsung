# Isla Dinámica para Samsung (One UI)

Prototipo de APK que lleva una **Isla Dinámica** al estilo de iOS a los Galaxy con
**One UI 7 / 8 (Android 15 / 16)**; funciona desde Android 12 (One UI 4).
La isla rodea la cámara frontal perforada, crece y se encoge para mostrar
llamadas, música, temporizadores, navegación, grabaciones, Live Updates y avisos del sistema,
sin interrumpir la app que estés usando.

La especificación funcional de partida es la guía *Isla Dinámica de iOS* (diciembre 2026);
el mapa de cada función a su implementación en Android está en
[`docs/FEATURE_MATRIX.md`](docs/FEATURE_MATRIX.md).

## Instalar

1. Descarga el APK desde la pestaña **Actions** del repositorio (artefacto `isla-dinamica-apk`)
   o compílalo (ver abajo). Usa `app-release.apk` (2 MB); `app-debug.apk` es para depurar.
2. Instálalo en el Galaxy (permite "Instalar apps desconocidas" para tu navegador o gestor de archivos).
3. Abre **Isla Dinámica** y completa la sección *Permisos*:
   - **Servicio de accesibilidad** → dibuja la isla sobre la barra de estado y la pantalla de bloqueo.
   - **Acceso a notificaciones** → llamadas, temporizadores, navegación, música, Live Updates.
   - **Notificaciones y dispositivos cercanos** → demo de Live Update y nombre/batería de auriculares.
   - **Batería sin restricciones** → que One UI no la cierre.
4. Si Android dice que el ajuste está **restringido**: *Ajustes > Aplicaciones > Isla Dinámica > ⋮ >
   Permitir ajustes restringidos*, y vuelve a activarlo (Android 13+ lo exige a los APK instalados a mano).
5. Ajusta *Posición y tamaño* hasta que la cápsula quede centrada sobre la cámara.
6. Usa la sección *Probar* para ver cada tipo de actividad sin esperar una llamada real.

## Gestos

| Gesto | Acción |
|---|---|
| Toque | Abre la app de la actividad (o descarta un aviso) |
| Pulsación prolongada | Expande / contrae |
| Deslizar horizontal | Cambia entre actividades; en la vista expandida, la contrae |
| Toque en la burbuja | Pasa esa actividad al frente |

## Compilar

Requisitos: JDK 17+ y Android SDK con la plataforma 36.

```bash
./gradlew testDebugUnitTest lintDebug assembleRelease
```

El APK queda en `app/build/outputs/apk/release/app-release.apk` (firmado con la clave de
depuración: válido para probar, no para publicar en tiendas).

## Límites (qué no puede hacer una app sin root)

Una app normal **no puede sustituir la SystemUI de Samsung**. Este prototipo se monta *encima*
del sistema con las API públicas, lo que implica:

- Las notificaciones de Samsung **siguen apareciendo** en la barra de estado y en la *Now Bar*;
  la isla las complementa, no las elimina.
- No hay forma pública de saber cuándo se autentica con huella o reconocimiento facial, ni de
  confirmar un pago NFC / Samsung Wallet: solo se detecta el desbloqueo.
- La isla queda por encima del panel de notificaciones al desplegarlo (pendiente de ocultar, ver la hoja de ruta).
- Cada app decide qué publica: la isla solo muestra lo que llega en notificaciones, sesiones
  multimedia o difusiones del sistema.

Para integrarla de verdad en el sistema (sustituir la barra de estado) haría falta una ROM
propia o un módulo con root (LSPosed); queda fuera del alcance de este prototipo.

## Trabajo en equipo (Claude Code + Codex)

Las reglas compartidas para agentes están en [`AGENTS.md`](AGENTS.md); la hoja de ruta y el
estado de cada función, en [`docs/FEATURE_MATRIX.md`](docs/FEATURE_MATRIX.md).
