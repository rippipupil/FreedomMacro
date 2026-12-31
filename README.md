# FreedomMacro

Macro para Bee Swarm Simulator (Roblox). Mira la pantalla y envía teclado y ratón; no lee la memoria del juego ni modifica Roblox. Empieza por Android, pensado para móviles en la nube (UgPhone), y después vendrá la versión de PC.

Automatiza tu cuenta: úsala bajo tu responsabilidad y revisa las normas de Roblox.

## Estado

| Versión | Contenido | Estado |
|---|---|---|
| 0.1 | Averiguar qué forma de enviar teclado y ratón funciona en el dispositivo | Falta probarla en UgPhone |
| 0.2 | Farmear con patrones y sprinklers, convertir, Wealth Clock y otras recogidas, macetas y néctar, barra rápida, reconexión | Probada solo con un juego simulado |
| 0.3 | Rutas de Natro Macro a los 17 campos y las 12 recogidas, sin grabar nada; busca una colmena libre si se desconecta | Probada solo con un juego simulado |
| Después | Detectar Haste y globo, tokens, bichos, más colmenas; versión de PC | Pendiente |

**Todavía no se ha probado en Roblox de verdad.** Las rutas están probadas por los usuarios de Natro en PC, pero en el móvil pueden necesitar ajustes, igual que la lectura de la pantalla.

## Primer uso

1. Instala la app y pulsa la prueba de teclado. Acepta el permiso de root.
2. En Ajustes, pon tu número de colmena, tus abejas, tu velocidad sin Haste, el campo, el patrón y las teclas de la barra rápida. La colmena 1 es la más cercana al cañón rojo.
3. Entra en Bee Swarm, reclama tu colmena y abre el panel flotante.
4. **Teclas**: prueba las tres formas y quédate con una que mueva al personaje.
5. **Rutas → Colmena**: gira la cámara hasta tener la colmena a la espalda y guarda.
6. **Rutas → Probar**: comprueba que llega bien a tu campo.
7. Pulsa **Empezar**.

Con 25 abejas usa el cañón rojo y el planeador; hace falta tener paracaídas o planeador equipado. Si no encuentra el cañón, o eliges «Ir siempre andando», va a pie.

Si una ruta no llega bien, puedes grabar la tuya con **Grabar**, llevando al personaje con los botones. Mientras exista, se usa en lugar de la de Natro.

## Cómo funciona

Cada vuelta empieza en la colmena: reaparece, corrige la cámara, convierte y hace una sola tarea (cosechar, recoger, plantar o farmear). Así un error de posición nunca se arrastra a la siguiente.

- Lee la mochila por la barra «Pollen» y sabe que ha llegado a un sitio por el aviso azul de acción.
- Solo pulsa teclas si Roblox está delante. Si cambias de app se queda en pausa hasta 3 minutos; si el juego se cierra, lo vuelve a abrir.
- Si la imagen se congela, desaparece la barra o no encuentra la colmena, vuelve a entrar en el juego.
- Para plantar elige el campo cuyo néctar vaya más corto respecto a tu objetivo. El néctar es un cálculo, no lo lee de la pantalla.

Las tres formas de enviar teclas necesitan root:

- **uhid**: un teclado y ratón USB simulados con `/dev/uhid`.
- **uinput**: un teclado y ratón creados con `/dev/uinput`.
- **inject**: eventos inyectados por Android, sin crear ningún dispositivo.

La app arranca procesos con root que solo reciben órdenes por su entrada estándar, sin abrir puertos. Si la app se cierra, sueltan todas las teclas.

## Compilar

Las rutas de Natro están traducidas en `natro.txt`. Para actualizarlas:

```
python3 herramientas/natro_rutas.py CARPETA_DE_NATRO > android/app/src/main/resources/app/freedommacro/core/natro.txt
```

Hace falta JDK 17 o superior, Gradle 8.9 o superior y el SDK de Android con la plataforma 34, NDK 27.2.12479018 y CMake 3.22.1.

```
cd android
gradle assembleDebug testDebugUnitTest
```

`android/simulador` es un juego de mentira para probar la macro en un emulador. Usa el mismo identificador que Roblox, así que no lo instales en un dispositivo que lo tenga.

## Licencia

[GPL-3.0](LICENSE) o posterior.

Las rutas (`natro.txt`), la subida al cañón y la búsqueda de colmena vienen de [Natro Macro](https://github.com/NatroTeam/NatroMacro), Copyright © Natro Team, con la misma licencia, y están modificadas para Android. Los autores de cada ruta constan en `natro.txt`. FreedomMacro no está hecha ni respaldada por Natro Team.

La investigación sobre el juego y otras macros está en [investigacion-bee-swarm](investigacion-bee-swarm/bee-swarm-y-macros.md).
