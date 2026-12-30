# FreedomMacro

Macro para Bee Swarm Simulator (Roblox). Mira la pantalla y envía teclado y ratón; no lee la memoria del juego ni modifica Roblox. Empieza por Android, pensado para móviles en la nube (UgPhone), y después vendrá la versión de PC.

Automatiza tu cuenta: úsala bajo tu responsabilidad y revisa las normas de Roblox.

## Estado

| Versión | Contenido | Estado |
|---|---|---|
| 0.1 | Averiguar qué forma de enviar teclado y ratón funciona en el dispositivo | Falta probarla en UgPhone |
| Después | Lectura de pantalla, ir al campo, sprinklers, patrones, conversión, Wealth Clock, macetas y néctar (colmena azul) | Pendiente |

## Las tres formas que prueba la 0.1

Todas necesitan root.

- **uhid**: un teclado y ratón USB simulados con `/dev/uhid`.
- **uinput**: un teclado y ratón creados con `/dev/uinput`.
- **inject**: eventos inyectados por Android, sin crear ningún dispositivo.

La app arranca un proceso con root que solo recibe órdenes por su entrada estándar, sin abrir puertos. Si la app se cierra, ese proceso suelta todas las teclas.

## Compilar

Hace falta JDK 17 o superior, Gradle 8.9 o superior y el SDK de Android con la plataforma 34, NDK 27.2.12479018 y CMake 3.22.1.

```
cd android
gradle assembleDebug testDebugUnitTest
```

La investigación sobre el juego y otras macros está en [investigacion-bee-swarm](investigacion-bee-swarm/bee-swarm-y-macros.md).
