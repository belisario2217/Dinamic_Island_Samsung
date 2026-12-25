# Guía para agentes (Codex, Claude Code y personas)

Proyecto: prototipo Android de una Isla Dinámica para Samsung One UI. Kotlin + Jetpack Compose,
un solo módulo `:app`, paquete `com.belisario.dynamicisland`, minSdk 31, target/compile 36.

## Comandos

```bash
./gradlew testDebugUnitTest   # pruebas JVM (rápidas, sin dispositivo)
./gradlew lintDebug           # lint; los errores rompen la CI
./gradlew assembleRelease     # APK de 2 MB firmado con la clave debug
```

Ejecuta los tres antes de abrir un PR. La CI (`.github/workflows/android.yml`) hace lo mismo y
publica el APK como artefacto.

## Arquitectura

```
productores ──► IslandRepository (StateFlow) ──► IslandRoot (Compose en ventana overlay)
```

| Carpeta | Responsabilidad |
|---|---|
| `model/` | `IslandActivity`, `ActivityKind` (prioridad), `Glyph`, `AlertTopic`. Sin Compose. |
| `data/` | `IslandRepository` (fuente única de verdad, caducidad de avisos), `SettingsStore`, `arrangeActivities` (orden puro). |
| `notifications/` | `IslandNotificationListener` → `NotificationMapper.snapshot` → `NotificationClassifier.classify` (puro, con tests) → `toActivity`. `KnownApps` lista paquetes de Samsung/Google. |
| `media/` | `MediaSessionTracker`: sesiones multimedia → actividad `media` con controles. |
| `system/` | `SystemEventMonitor`: carga, batería, sonido, No molestar, Bluetooth, zona Wi-Fi, desbloqueo, linterna, privacidad. `TorchController`. |
| `overlay/` | `IslandAccessibilityService` aloja `IslandOverlayWindow`: dos ventanas `TYPE_ACCESSIBILITY_OVERLAY`, una de dibujo de tamaño fijo y sin toques, y otra invisible ajustada a la isla que reenvía los toques. No vuelvas a una sola ventana WRAP_CONTENT: redimensionarla en cada fotograma hace temblar la animación. |
| `ui/island/` | La isla: `DynamicIsland` (estados y gestos), `CompactContent`, `ExpandedContent`, `Primitives`, `Glyphs`. |
| `ui/setup/` | App de ajustes, permisos y `DemoScenarios`. |
| `external/` | `ExternalCommandReceiver`: API opt-in para Tasker. |

## Reglas

- Cualquier nueva fuente publica `IslandActivity` en `IslandRepository`; la UI nunca consulta
  servicios del sistema directamente.
- Ids con prefijo por origen: `n:` notificación, `media`, `sys:` sistema, `alert:` aviso breve,
  `demo:` demo, `ext:` externo. Cada productor limpia solo sus prefijos.
- La lógica de decisión debe ser pura y tener test en `app/src/test` (ver `NotificationClassifierTest`).
- Nuevas apps soportadas: añade el paquete en `KnownApps` y un caso en el test.
- Nada de texto bajo el centro de la franja superior: ahí está la cámara perforada.
- Animaciones de la isla: usa los muelles de `IslandMotion` y `MorphingIslandShape`; marca con `Modifier.touchRegion(...)` cualquier elemento nuevo que deba recibir toques.
- Textos de la interfaz en español. Sin dependencias nuevas sin motivo claro.
- No subas claves de firma, `local.properties` ni APKs.
- Mantén `docs/FEATURE_MATRIX.md` al día cuando cambie el estado de una función.

## Coordinación entre agentes

- Trabaja en una rama propia (`codex/<tema>` o `claude/<tema>`) y abre PR contra `main`.
- Elige una fila "Pendiente" de `docs/FEATURE_MATRIX.md`, márcala "En curso (<agente>)" en tu PR
  para evitar trabajo duplicado.
- PRs pequeños y temáticos; describe cómo probaste (test, demo, dispositivo real y modelo).
