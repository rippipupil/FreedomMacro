# Bee Swarm Simulator y sus macros: investigación

Fecha: 30 de diciembre de 2026. Todo sale de wikis, guías, documentación y código leído. **Nada se ha probado dentro del juego ni se ha ejecutado ninguna macro.** Lo dudoso está marcado con ⚠️ y reunido en la sección 14.

## Índice
1. Lo que más condiciona el proyecto
2. El bucle del juego
3. Mapa y campos
4. Tokens de habilidad
5. Movimiento
6. Boosts y buffs
7. Conversión, globo y néctar
8. Macetas (planters)
9. Mobs, jefes y Vicious Bee
10. Máquinas, eventos y minijuegos
11. Misiones y progresión
12. Beesmas 2026
13. Las macros por dentro
14. Dudas y huecos
15. Fuentes

---

## 1. Lo que más condiciona el proyecto

- **El juego cambió el 25 de diciembre de 2026.** Hay menú de misiones nuevo, misiones fijadas, inventario en cuadrícula, avisos nuevos y peleas nuevas de King Beetle y Tunnel Bear. Entre el 26 y el 28 de diciembre Natro cambió en su repositorio de desarrollo las imágenes de "You died", del botón E, de conversión y del ajuste de pantalla. Las imágenes de referencia de macros viejas no son de fiar: hay que capturar nuevas.
- **Todas las macros serias funcionan igual**: miran la pantalla y simulan teclado y ratón. Ninguna lee la memoria ni inyecta código.
- **Android es viable y ya existe** (Revolution Mobile y Silly Macro). La clave es crear un teclado y ratón virtuales, no simular toques.
- **iPhone: no encontré ninguna macro.** Revolution Mobile dice que iOS no le da forma de pulsar teclas.
- **Licencia**: Natro, Fuzzy, Silly Macro y Aurex son GPL-3.0. Si copiamos su código o sus rutas y distribuimos la macro, tendría que ser GPL-3.0 y con el código publicado. Estudiar cómo funcionan y escribir lo nuestro no obliga a eso.

## 2. El bucle del juego

1. Recoges **polen** de las flores con la herramienta, las abejas, los tokens y las pasivas.
2. La **mochila** se llena (capacidad).
3. Vuelves a la **colmena** y las abejas convierten polen en **miel**.
4. Gastas la miel en abejas, huecos, equipo y nivel.

Datos de base:
- 6 colmenas por servidor; de 25 a 50 huecos por colmena; 46 tipos de abeja; nivel máximo 25.
- La energía limita a las abejas: al agotarse, duermen en la colmena. Fórmula: `base × (1 + 0,05 × (nivel − 1)) × Polar Power + mutación`.
- Si una abeja tiene menos nivel que el mob, acierta con probabilidad `1 / 2^(diferencia)`.
- Gifted: ×1,5 a recolección, conversión y ataque, más un bonus de colmena que no se acumula entre abejas iguales.

**Tamaño de flor:** simple ×1, doble ×2, triple ×3, grande ×4, estrella ×5. Las dos últimas solo salen por polinización. Reservas de polen: 30 / 45 / 60 / 75 / 90.

**Aspersores (sprinklers)**

| Aspersor | Cantidad | Radio | Potencia | Cada | Montaje |
|---|---|---|---|---|---|
| Basic | 1 | 7 | 7 | 5 s | 6 s |
| Silver | 2 | 7 | 7 | 4,5 s | 5 s |
| Golden | 3 | 8 | 8 | 4,5 s | 5 s |
| Diamond | 4 | 8 | 9 | 4 s | 4 s |
| Supreme Saturator | 1 | 16 | 10 | 1 s | 3 s |

Mínimo 8 flores entre los tuyos. **Desaparecen al morir o salir del juego**, así que hay que recolocarlos después de cada reset.

## 3. Mapa y campos

| Campo | Color | Abejas | Flores | Néctar | Mobs y notas |
|---|---|---|---|---|---|
| Sunflower | Blanco | 0 | 20×33 | Satisfying | Anomalía Beams; empieza Stick Bug |
| Dandelion | Blanco | 0 | 36×18 | Comforting | |
| Mushroom | Rojo | 0 | 32×23 | Motivating | Ladybug |
| Blue Flower | Azul | 0 | 43×17 | Refreshing | Rhino; entrada a King Beetle |
| Clover | Mixto | 0 | 29×26 | Invigorating | Ladybug, Rhino, Vicious 1–3 |
| Strawberry | Rojo | 5 | 22×26 | Refreshing | 2 Ladybugs |
| Spider | Blanco | 5 | 28×26 | Motivating | Spider, Vicious 2–4 |
| Bamboo | Azul | 5 | 39×18 | Comforting | 2 Rhinos; anomalía Shoots |
| Pineapple | Blanco | 10 | 33×23 | Satisfying | Mantis, Rhino |
| Stump | Azul | 10 | 563 flores | Motivating | Stump Snail |
| Cactus | Mixto | 15 | 33×18 | Invigorating | Werewolf, Vicious 4–7 |
| Pumpkin | Mixto | 15 | 33×17 | Satisfying | Werewolf |
| Pine Tree | Azul | 15 | 31×23 | Comforting | 2 Mantis, Werewolf; mejor campo azul |
| Rose | Rojo | 15 | 31×20 | Motivating | 2 Scorpions, Vicious 5–7; anomalía Brambles |
| Mountain Top | Rojo/azul | 25 | 24×28 | Invigorating | Mondo Chick, Vicious 6–8 |
| Pepper | Rojo | 35 | 27×21 | Invigorating | Vicious 9–12; mejor campo rojo |
| Coconut | Blanco | 35 | 30×21 | Refreshing | Coconut Crab |

**Transporte:** cañón amarillo (12 tipos de abeja, lleva al inicio), azul (16, lleva hacia Clover) y rojo (25, lleva a Mountain Top). Comparten 5 s de espera. El planeador va a velocidad 70, **no le afecta el haste** y se abre saltando dos veces en el aire. Cañón rojo + planeador es la ruta estándar de las macros.

## 4. Tokens de habilidad

Los sueltan las abejas y solo los ve su dueño. Las macros con IA consisten en decidir cuál recoger.

- **Tiempo medio de aparición:** `enfriamiento + espera entre intentos ÷ probabilidad`.
- **Los duplicados** flotan, duran el doble y se activan al estar 1 s debajo.
- **Token Link** recoge todos los demás tokens activos.

| Token | Efecto | Tope | Dura |
|---|---|---|---|
| Boost rojo/azul/blanco | ×1,2 polen de ese color | ×3 (10) | 15 s |
| Haste | ×1,1 velocidad | ×2 (10) | 20 s |
| Focus | +3 % crítico | +30 % (10) | 20 s |
| Melody | +100 % poder crítico | – | 30 s |
| Baby Love | ×2 polen, +50 % suerte | – | 30 s |
| Inspire | ×2 polen | ×51 (50) | 5 s |
| Bomb Combo | ×1,25 poder de bomba | ×3,5 (10) | 5 s |
| Rage | +1 ataque | +4 (4) | 45 s |
| Bear Morph | ×2 polen; fija la velocidad base en 24 | – | 30 s |
| Pollen Mark | ×1,5 polen dentro del círculo | ×2,5 (3) | mientras estés dentro |
| Honey Mark | ×1,25 conversión y 2 enlaces | ×1,75 (3) | mientras estés dentro |
| Precision | +2 % supercrítico | 20 % (10) | 1 min |

**Pasivas que cambian la prioridad de los tokens:**
- **Pop Star** (azul): cada 30 boosts, 45 s. Explotar burbujas la sube hasta ×4,5 de polen azul y alarga Bubble Bloat hasta 2,5 h.
- **Scorching Star** (rojo): cada 30 boosts, 45 s. Estar junto a llamas la sube hasta ×5.
- **Gummy Star** (blanco): 2 % por gumdrop o al 75.º; crece con el goo.
- **Guiding Star**: cada 250 boosts; ×2,5 de polen en un campo durante 10 min.
- **Star Shower** (40 boosts o marks), **Star Saw** (3 stingers), **Diamond Drain** (30 tokens azules), **Coin Scatter** (20 marks), **Petal Storm** (30 boosts).

## 5. Movimiento

Es el punto más delicado: casi todas las rutas se recorren "a ciegas", por distancia.

- 1 casilla de flor = 4 studs (dato de Natro).
- Fórmula que usa Natro: `(base + 10 si Coconut Haste + 4 si Bear Morph) × 1,1 Hasty Guard × 1,15 Hasty gifted × (1 + 0,1 × haste) × 2 Haste+ × 1,2 Oil × 1,25 Super Smoothie`.
- La macro lee los iconos de buff arriba de la pantalla y recalcula la velocidad mientras camina.
- Si la velocidad configurada está mal, fallan la entrada al campo, el aspersor y la vuelta. Las tres guías de problemas que leí lo repiten.
- Correcciones: buscar el aspersor en pantalla y volver a él, y reset + detección de la colmena cuando se pierde.

## 6. Boosts y buffs

- Cada nivel de boost de campo suma +100 %, con tope de ×4 y 15 min. **Cada nivel nuevo reinicia los 15 min.** Un Hive Combo nuevo sube el tope a 5.
- **Los dados sustituyen al dado anterior, no se suman.** Orden habitual: Glitter primero y Loaded Dice después.

| Fuente | Resultado | Espera |
|---|---|---|
| Booster azul | Blue Flower +300 %; Bamboo, Pine Tree o Stump +100 % | 45 min |
| Booster rojo | Mushroom +300 %; Strawberry, Rose o Pepper +100 % | 45 min |
| Booster de montaña | Sunflower/Dandelion +300 %; Spider/Clover/Pineapple/Pumpkin +200 %; Cactus +100 % | 45 min |
| Glitter | +100 % en tu campo; maceta +25 % | 15 min 5 s |
| Field Dice | +100 % en 1 campo al azar | 1 s |
| Smooth Dice | +200 % en 2 campos | 2 s |
| Loaded Dice | +300 % en 3 campos; el 4.º seguido acierta seguro | 3 s |
| Coconut Dispenser | +100 % en Coconut | 4 h |

**Consumibles:** Extractos, Oil, Enzymes, Glue y Tropical Drink, 10 min. Purple Potion, 15 min. Super Smoothie, 20 min (quita y bloquea los anteriores). Marshmallow Bee, 30 min. Repetirlos solo reinicia el tiempo.

Las guías coinciden en no gastar materiales en boosts al principio: apenas dan miel extra.

## 7. Conversión, globo y néctar

- **Instant Converter:** 3 en el mapa, 1 ticket, 15 min de espera cada uno.
- **Globo de colmena:** se convierte después de la mochila y da Balloon Blessing (hasta ×100: ×4 de capacidad y ×2,5 de miel en colmena). Dura 1 h y se renueva al convertir un globo entero. Su polen se pierde con el tiempo: decidir cuándo convertirlo es una función propia de cada macro.
- **Néctar:** 5 tipos, hasta 24 h. Fuerza: `mín + (máx − mín) × (segundos ÷ 86.400)^0,7`. Medio día ya da la mayor parte.

| Néctar | Para qué sirve |
|---|---|
| Comforting | Polen azul y conversión en colmena |
| Motivating | Polen azul, conversión y ritmo de habilidades |
| Satisfying | Polen blanco y miel en colmena |
| Refreshing | Polen rojo, conversión azul e instantánea |
| Invigorating | Polen rojo, conversión y ataque |

Prioridad azul: Motivating y Comforting primero, luego Satisfying, Refreshing e Invigorating. ⚠️ Las guías cambian el orden de los dos primeros.

## 8. Macetas (planters)

- Máximo 3 a la vez, una de cada tipo y una por campo.
- Solo crecen contigo dentro del juego (o 24 h más con Offline Voucher).
- Glitter +25 %; nubes +8 % cada una, hasta +20 %.
- Cosechar **degrada el campo** entre 1 y 48 h: conviene rotar.
- Desde el 95 % pueden echar humo y soltar un Puffshroom.
- No se pueden cosechar durante el Robo Bear Challenge.

| Maceta | Crece | Extra de néctar |
|---|---|---|
| Paper* | 1 h | ×0,75 |
| Plastic | 2 h | – |
| Ticket* | 2 h | ×2 |
| Sticker* | 3 h | ×2 |
| Candy | 4 h | Motivating ×1,2 |
| Festive* | 4 h | ×3 |
| Red Clay | 6 h | Invigorating y Satisfying ×1,2 |
| Blue Clay | 6 h | Refreshing y Comforting ×1,2 |
| Tacky | 8 h | Satisfying y Comforting ×1,25 |
| Pesticide | 10 h | Satisfying y Motivating ×1,3 |
| Heat-Treated | 12 h | Invigorating y Motivating ×1,4 |
| Hydroponic | 12 h | Refreshing y Comforting ×1,4 |
| Petal | 14 h | Comforting y Satisfying ×1,5 |
| Planter Of Plenty | 16 h | todos ×1,5 |

\* De un solo uso. Hay combinaciones maceta + campo con premio garantizado (por ejemplo Caustic o Swirled Wax una vez al mes).

## 9. Mobs, jefes y Vicious Bee

El tiempo entre paréntesis es con Vicious Bee gifted (−15 %).

| Mob | Dónde | Vida | Reaparece |
|---|---|---|---|
| Ladybug | Mushroom, Clover, Strawberry | 12–28 | 5 min (4:15) |
| Rhino Beetle | Blue Flower, Clover, Bamboo, Pineapple | 10–34 | 5 min (4:15) |
| Mantis | Pineapple, Pine Tree | 115–165 | 20 min (17) |
| Scorpion | Rose | 170–200 | 20 min (17) |
| Spider | Spider | 100 | 30 min (25:30) |
| Werewolf | Cactus, Pumpkin, Pine Tree | 250 | 1 h (51 min) |
| Commando Chick | Su escondite | 150–10 M | 30 min; guarda la vida |
| King Beetle | Su guarida | 2.500 | 24 h |
| Coconut Crab | Coconut | 250.000 | 36 h; no guarda la vida |
| Tunnel Bear | Túnel | 10.000 | 48 h; mata de un toque |
| Stump Snail | Stump | 30 M | 96 h; guarda la vida |
| Mondo Chick | Mountain Top | 300.000 | Cada hora en punto; se va a los 15 min |

**Mondo Chick:** pierde 333 de vida por segundo él solo. Cuanto antes muere, más bendición: ×10 en menos de 5 s, ×6 en 21–30 s, ×1 pasados 10 min.

**Vicious Bee (stingers):**
- Aparece cada 10–30 min, mucho más de noche. La noche dura 2 min 35 s.
- Campos y nivel: Clover 1–3, Spider 2–4, Cactus 4–7, Rose 5–7, Mountain Top 6–8, Pepper 9–12.
- 1 a 4 stingers según nivel (6 a 15 si es gifted), más 5 en la primera del día (22 h).
- Cuenta con hacerle cualquier daño, aunque mueras. Por eso existe "Vic Hop": saltar de servidor buscándola.

⚠️ **King Beetle y Tunnel Bear tienen peleas nuevas** en una arena aparte con cinemática. Las fuentes no detallan la mecánica. La vida de la tabla puede ser solo la versión antigua.

## 10. Máquinas, eventos y minijuegos

| Qué | Cada |
|---|---|
| Wealth Clock | 1 h (hasta 5 tickets y +5 % miel; se reinicia al salir) |
| Honey y Treat Dispenser | 1 h |
| Blueberry, Strawberry y Coconut Dispenser | 4 h |
| Ant Pass gratis | 2 h |
| Royal Jelly, Glue y Robo Pass gratis | 22 h |
| Memory Match normal / Mega / Night / Extreme | 2 / 4 / 8 / 8 h |
| Honeystorm | 4 h |
| Wind Shrine | 1 h |
| Sticker Printer | 1 h |
| Blender | 5 min por objeto |
| Invocar sprout / meteoros | 16 h / 22 h |
| Stick Bug gratis | 36 h (o 50 tickets) |

- **Memory Match:** tablero 4×4 (Extreme 4×5), 3 intentos (Extreme 5), más hasta 3 por insignias.
- **Ant Challenge:** 5 min; 150 puntos para amuleto supremo.
- **Robo Bear Challenge:** 25 rondas de 5 min. Pide decidir misión, abejas y mejoras: es lo más difícil de automatizar y no vi ninguna macro que lo haga entero (Revolution solo mueve las cuentas secundarias).
- **Puffshrooms:** minutos 15 y 45 de cada hora; duran 5 min.
- **Sprouts:** se van tras 5 min sin que nadie los toque.
- **Sticker Stack:** 15 min + 10 s por pegatina única, hasta 1 h; cuesta 25 tickets o una pegatina.

## 11. Misiones y progresión

**Misiones repetibles** (las que interesan a una macro):
- **Polar Bear:** 20 distintas, piden mobs y polen. Cada una da +5 % de energía para siempre. Meta de las guías: 500 y luego 1.500+.
- **Brown Bear:** 41 distintas, solo polen, una por hora; escalan con el número completado.
- **Black Bear:** una por hora al acabar su cadena.
- **Bucko y Riley:** necesitan Translator; 150 misiones desbloquean Hydroponic / Heat-Treated y 250, Tide Popper / Dark Scythe.
- **Honey Bee:** da ×2 de conversión 30 min.

**Etapas:**
1. 0–25 abejas: huevos de misiones y primeras herramientas.
2. 25–35: empezar colmena azul.
3. 35–45: gifted y equipo base.
4. 45+: conseguir el Supreme Star Amulet con Pop Star.
5. Después: míticas, luego gifted, luego nivel.
6. Nivel 20+: valorar cambiar a roja o blanca.

**Por color:** azul es la más barata, estable y la mejor para dejar una macro (15–18 Buoyant y 7–10 Tadpole). Roja (Precise, Spicy, Vector) y blanca (Vector) dan más al final, pero exigen juego activo y cuentas secundarias.

## 12. Beesmas 2026

Empezó el 25 de diciembre; el contador apunta al 1 de marzo de 2027.

- **204 Hive Combos:** bonus por poner ciertas abejas juntas. No se solapan.
- **Lobs:** proyectiles que hay que atrapar antes de que caigan. Afecta a la prioridad de la IA de recolección.
- **Anomalías** en Sunflower (seguir el rayo blanco y evitar los rojos, 3 min), Bamboo (hacer crecer brotes y trepar) y Rose (limpiar zarzas). Se activan con un combo de la forma de la runa o con un Rune Shard.

| Máquina | Cada |
|---|---|
| Honey Wreath | 30 min |
| Stockings | 1 h |
| Feast y Snowbear | 90 min |
| Snow Machine y Gingerbread House | 2 h |
| Honeyday Candles | 4 h |
| Samovar | 6 h |
| Lid Art | 8 h |

⚠️ Estos tiempos vienen de años anteriores; casi ninguno está confirmado para 2026.

## 13. Las macros por dentro

| | Natro | Revolution | Fuzzy | Revolution Mobile | Silly Macro |
|---|---|---|---|---|---|
| Sistema | Windows | Windows, Mac | Windows, Mac | Android 11+ | Android 13+ |
| Código | Abierto, GPL-3.0 | Cerrado | Abierto, GPL-3.0 | Cerrado | Abierto, GPL-3.0 |
| Lenguaje | AutoHotkey v2 | No publicado; patrones en Lua | Python | No publicado | Java |
| Recolección | Patrones fijos | IA o patrones | IA o patrones | Patrones | Patrones |
| Precio | Gratis | Gratis; Pro desde 5 $/mes | Gratis | Beta | Gratis |

Otras abiertas: **Aurex** (C++, Windows/Mac/Linux), **Natrux** (Linux, usa rutas de Natro).

### Natro
- Bucle infinito sobre una lista de prioridad: noche, Mondo, macetas, bichos, recogidas, misiones, boosts y recolectar. **Recolectar es el relleno**; lo demás lo interrumpe.
- Mientras recolecta revisa cada 250 ms desconexión, muerte y noche; cada segundo mochila, miel parada y eventos; cada 5 s misiones.
- Si se pierde: reset, busca la colmena por imagen y, tras 10 fallos, reinicia Roblox.
- También: mata Vicious Bee, macetas por néctar, 6 personajes de misión, Memory Match, Blender, Wind Shrine, pegatinas, boosts automáticos, control por Discord e informe cada hora.

### Revolution
- La IA detecta tokens y puntúa cada uno: `(peso base ajustado por reglas) × distancia, antigüedad, seguridad de la detección, aspersor, zona y tokens cercanos`. Sigue con el elegido salvo que aparezca otro claramente mejor.
- **AI Studio** permite editar pesos y reglas, y probarlas en un simulador.
- Vic Hop y Mondo Hop con cuentas buscadoras, Tad Sync, apoyo en Robo Bear, IA para el botín, línea de tiempo de macetas, búsqueda de rutas sin resetear.
- Requisitos: mínimo 1366×768, escala 100 %, sin HDR, cámara Classic.
- El plan Pro añade modelo Ultra, estrategias rojas avanzadas, colmena mixta, control remoto y más cuentas.

### Fuzzy
- La abierta con más funciones que encontré y con cambios a diario esta semana.
- 11 personajes de misión, incluidas misiones de Beesmas; todos los jefes; cola de Blender de 20; alts por Discord; vídeo en directo; reglas por tarea (hora, espera, veces por hora).
- Modelos de IA separados para tokens, aspersor, pétalos, Vicious Bee y texto.

### Android
- **Revolution Mobile** empareja la app con la "Depuración inalámbrica" del propio teléfono: sin root ni PC. Cierra el juego si el móvil se calienta.
- **Silly Macro** crea un teclado y ratón USB virtuales mediante Shizuku. Solo Pine Tree está probado en vivo.
- Límites comunes: hay que reactivar la depuración tras reiniciar; Xiaomi y OPPO piden ajustes extra; los móviles en la nube no sirven.

### Fallos que más se repiten
1. Resolución, escala, HDR o color de pantalla: no reconoce la interfaz. Las incidencias de Natro de diciembre son sobre todo esto y resets en bucle.
2. Velocidad de movimiento mal puesta.
3. Cámara o movimiento en modo incorrecto; Windows que cree tener pantalla táctil.
4. Una actualización del juego cambia un icono o un texto.
5. No volver a entrar tras una desconexión.

## 14. Dudas y huecos

- **Normas.** Dot Esports y Revolution dicen que Onett ve bien las macros de recolección, pero no encontré su mensaje original. Tampoco pude confirmar el texto actual de Roblox. Las propias macros avisan de que es bajo tu riesgo.
- **King Beetle y Tunnel Bear nuevos:** sin mecánica documentada.
- **Tiempos de Beesmas y runas:** cambian según la fuente.
- **iPhone:** no pude comprobar alternativas con hardware externo.
- **Revolution** es cerrada: lo descrito es su documentación, no su código.
- **Leído solo en parte:** listas completas de misiones, beequips, los 204 combos uno a uno, pegatinas y amuletos.
- **Falta lo más importante para programar:** capturas y vídeo reales de tu juego, en PC y en móvil.

## 15. Fuentes

- Juego: [wiki de Fandom](https://bee-swarm-simulator.fandom.com/wiki/Bee_Swarm_Simulator) · [guía de Beesmas](https://bssmeta.org/guides/beesmas) · [progresión](https://bssmeta.org/guides/progression) · [colmenas](https://bssmeta.org/guides/hive-meta) · [boosts](https://bssmeta.org/guides/boosting) · [macetas](https://bssmeta.org/guides/planters) · [mobs](https://bssmeta.org/guides/mobs) · [actividades](https://bssmeta.org/guides/activities)
- Macros: [Natro](https://github.com/NatroTeam/NatroMacro) · [Natro desarrollo](https://github.com/NatroTeam/NatroMacroDev) · [Revolution](https://revolutionmacro.com) · [Revolution Mobile](https://github.com/nosyliam/RevolutionMobile) · [Fuzzy](https://github.com/Fuzzy-Team/Fuzzy-Macro) · [Silly Macro](https://github.com/mfligt12/silly-macro)
- Normas: [Dot Esports](https://dotesports.com/roblox/news/how-to-macro-in-bee-swarm-simulator) · [normas de Roblox](https://about.roblox.com/community-standards)
