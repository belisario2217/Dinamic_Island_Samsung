# Mapa de funciones: guía iOS → Android / One UI

Estado: ✅ hecho · 🟡 parcial · ⏳ pendiente · ⛔ imposible sin root/ROM.
"Fuente" indica de dónde saca el dato la isla.

## Estados visuales

| Función (guía iOS) | Implementación | Estado |
|---|---|---|
| Inactiva (cápsula) | `IslandMode.Idle`, tamaño calibrable | ✅ |
| Compacta | `CompactContent`: icono izquierda, dato derecha, centro libre para la cámara | ✅ |
| Mínima / múltiple | Burbuja separada para la 2.ª actividad; la isla principal sigue centrada | ✅ |
| Expandida | `ExpandedContent` con controles; auto-contracción a los 8 s | ✅ |
| Transiciones fluidas | `AnimatedContent` + muelles; ondas de audio, anillos y barras de progreso | ✅ |
| Hasta tres actividades | Hoy se ven dos (principal + burbuja) | ⏳ |

## Actividades nativas

| Función | Fuente en Android | Estado |
|---|---|---|
| Llamadas (entrante / en curso) | Notificación `CallStyle` o paquetes de marcador Samsung/Google; botones con `EXTRA_ANSWER/DECLINE/HANG_UP_INTENT` | ✅ (probar en Galaxy real) |
| Videollamadas WhatsApp/Meet… | Mismo camino `CallStyle` | 🟡 depende de la app |
| Multimedia | `MediaSessionManager` (carátula, color, progreso, anterior/pausa/siguiente) | ✅ |
| Temporizador / cronómetro | Notificación del Reloj Samsung (cronómetro de la notificación) | ✅ |
| Navegación | Categoría `navigation` o Maps/Waze | ✅ |
| Grabadora de voz | Notificación de Samsung Voice Recorder | ✅ |
| Grabación de pantalla | Notificación de Samsung Screen Recorder | ✅ |
| Zona Wi-Fi (punto de acceso) | Difusión `WIFI_AP_STATE_CHANGED` | ✅ |
| Smart View / transmisión | Notificación de Smart View | 🟡 |
| Seek en la barra de música | `transportControls.seekTo` | ⏳ |

## Alertas del sistema

| Función | Fuente | Estado |
|---|---|---|
| Desbloqueo | `ACTION_USER_PRESENT` | ✅ |
| Huella / reconocimiento facial | Sin API pública | ⛔ |
| Samsung Pay / Wallet | Sin API pública; posible vía notificación de Wallet | ⏳ investigar |
| Carga y batería baja | `ACTION_POWER_CONNECTED`, `ACTION_BATTERY_LOW` | ✅ |
| Tipo de carga (súper rápida) | Extras ocultos de One UI | ⏳ |
| Auriculares / accesorios + batería | `ACL_CONNECTED` + `BATTERY_LEVEL_CHANGED` | ✅ |
| Quick Share (AirDrop) | Notificación con progreso → `PROGRESS` | 🟡 |
| Sonido / vibración / silencio | `RINGER_MODE_CHANGED_ACTION` | ✅ |
| No molestar / modos | `ACTION_INTERRUPTION_FILTER_CHANGED` | ✅ (modos de One UI ⏳) |
| Atajos / automatizaciones | `ExternalCommandReceiver` (Tasker); Rutinas de Bixby ⏳ | 🟡 |
| Linterna con intensidad | `TorchCallback` + `turnOnTorchWithStrengthLevel` | ✅ |
| NFC, llaves digitales, SIM | Sin API pública general | ⛔ / ⏳ |
| Indicadores cámara / micrófono | `CameraManager.AvailabilityCallback`, `AudioRecordingCallback` | ✅ |

## Actividades en vivo (apps de terceros)

| Función | Fuente | Estado |
|---|---|---|
| Live Updates de Android 16 (equivalente a Live Activities) | `FLAG_PROMOTED_ONGOING` / `ProgressStyle` → `LIVE_UPDATE` | ✅ |
| Descargas y progreso | Notificación en curso con progreso | ✅ |
| Entregas, transporte, vuelos, deportes | Llegan como Live Update o notificación en curso de cada app | 🟡 según app |
| Vista previa de notificaciones normales | Opción "Vista previa de notificaciones nuevas" | ✅ |

## Gestos y comportamiento

| Función | Estado |
|---|---|
| Toque abre la app | ✅ |
| Pulsación prolongada expande | ✅ |
| Deslizar cambia/contrae | ✅ |
| Actualizaciones importantes expanden solas | ✅ (`autoExpand`) |
| Prioridad entre actividades | ✅ (`ActivityKind.priority`; conserva la selección manual ante cambios de recencia) |
| Pantalla de bloqueo | ✅ (opcional, solo estados seguros; acciones bloqueadas; reevalúa al cambiar de ventana y tras desbloquear; validación en Galaxy pendiente) |
| Ocultar en horizontal | ✅ |
| No repetir la actividad de la app abierta; al salir de ella, la isla la "recibe" con un rebote | ✅ |
| Música en pausa: la isla vuelve a su tamaño pequeño | ✅ (a los 3 s) |
| Ocultar al desplegar el panel de notificaciones | ⏳ |
| Ocultar en apps a pantalla completa (vertical) | ⏳ |
| Ajustes por app (lista blanca/negra) | ⏳ |
| Ocultar las notificaciones duplicadas de la barra | ⛔ sin root (guía en ajustes para desactivar ventanas emergentes de Samsung) |

## Ideas siguientes

1. Probar en Galaxy S24/S25 (One UI 7/8) y ajustar `KnownApps` con los paquetes reales.
2. Ocultar la isla con el panel de notificaciones desplegado (eventos de ventana de accesibilidad).
3. Tercera actividad simultánea y lista blanca/negra de apps.
4. Pasar los textos de la UI a `strings.xml` (i18n).
5. Integración con Rutinas de Bixby mediante intents.
