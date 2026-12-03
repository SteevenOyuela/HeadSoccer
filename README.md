<div align="center">

# ⚽ DOPOSOCCER 2026-2

### Fútbol de cabezones 1 vs 1 con poderes por país, tienda de personajes e IA con personalidad

<img src="DOPOSoccer%28VisualStudioCode%29/resources/layerResources/Imagen_Capa_1.jpg" alt="Pantalla de inicio de DOPOSoccer" width="720"/>

![Java](https://img.shields.io/badge/Java-25-orange?logo=openjdk&logoColor=white)
![Swing](https://img.shields.io/badge/GUI-Java%20Swing-blue)
![JUnit](https://img.shields.io/badge/Tests-JUnit%204-25A162?logo=junit5&logoColor=white)
![Arquitectura](https://img.shields.io/badge/Arquitectura-por%20capas-8A2BE2)
![ECI](https://img.shields.io/badge/ECI-DOPO%202026--2-red)

</div>

---

## 📘 Descripción General

**DOPOSoccer** es un proyecto académico de la **Escuela Colombiana de Ingeniería Julio Garavito** (curso DOPO, 2026-2) que implementa en **Java + Swing** un juego de fútbol de cabezones **1 vs 1**. Cada jugador elige un **personaje**, un **país** (que le da su **tiro de poder** y un **efecto** sobre el rival), un **estadio**, un **balón** y el **tipo de partido**.

El juego se puede jugar **Jugador vs Jugador** en el mismo teclado o **Jugador vs Máquina** contra cuatro perfiles de inteligencia artificial. Al ganar partidos se obtienen **monedas** para comprar personajes en la **tienda** y **mejorar las estadísticas** del jugador. Además, el partido se puede **guardar en pausa y abrirse después** exactamente donde quedó, la cancha se juega en **tres resoluciones** y al terminar aparece la pantalla de **resultados** con **revancha** inmediata.

> 📄 Enunciado: `DOPOSoccer 2026-2.pdf` · 🧩 Diagrama UML: `ProyectoFinal(DOPOSoccer).asta`

---

## 🎯 Objetivos del Proyecto

- Diseñar un juego orientado a objetos con una **arquitectura por capas** clara.
- Separar la **lógica y la física** (dominio) de la **interfaz gráfica** (presentación) y de los **archivos** (persistencia).
- Aplicar **polimorfismo** y el **patrón Estrategia** en poderes, efectos e inteligencia artificial.
- Manejar errores de negocio con una excepción propia (`DOPOSoccerException`) y registrar los errores técnicos en un **log**.
- Persistir perfiles y partidos mediante **serialización**.
- Validar el comportamiento con **pruebas unitarias JUnit**.

---

## 🕹️ ¿Cómo se juega?

| Acción | 🟦 Jugador 1 (izquierda) | 🟥 Jugador 2 (derecha) |
|---|:---:|:---:|
| Moverse | `A` / `D` | `←` / `→` |
| Saltar | `W` | `↑` |
| Patear | `S` | `↓` |
| Tiro de poder | `Q` | `Espacio` |

- 🔋 La **barra de poder** se llena en 10 s (y suma +25 al recibir un gol). Al activarla, el jugador queda con **aura** y el siguiente toque al balón se convierte en un **tiro de poder**.
- ❤️ Las patadas al rival y los tiros de poder **quitan vida**. Si la vida llega a 0 hay **nocaut**: 3 s aturdido.
- ⏱️ Partidos **por tiempo** (1 a 99 minutos) o **por goles**. Si el tiempo se acaba empatado… ¡**MUERTE SÚBITA**! El siguiente gol gana.
- 🤖 Contra la máquina, el Jugador 1 puede usar **los dos** juegos de teclas.
- ⏸️ `P` o `Esc` pausan el partido. 🔇 `M` **silencia todo el juego** (o devuelve el sonido) en cualquier pantalla.
- 🎵 **Banda sonora:** música en los menús y durante el partido, un efecto al marcar gol y una canción propia de cada personaje al elegirlo.

---

## 🌍 Países, tiros de poder y efectos

<table>
<tr>
<th>País</th><th>Tiro</th><th>Daño</th><th>Efecto sobre el rival</th><th>Trayectoria</th>
</tr>
<tr>
<td><img src="DOPOSoccer%28VisualStudioCode%29/resources/flagResources/banderaColombia.jpg" width="40"/> Colombia</td>
<td>🔻 Encogimiento</td><td>35</td><td>Encogido 4 s</td><td>Globo que cae en picada</td>
</tr>
<tr>
<td><img src="DOPOSoccer%28VisualStudioCode%29/resources/flagResources/banderaCoreaDelSur.jpg" width="40"/> Corea del Sur</td>
<td>💙 Aura Azul</td><td>40</td><td>Empuje 1.5 s hacia su propio arco</td><td>Recto, 900 px/s, sin gravedad</td>
</tr>
<tr>
<td><img src="DOPOSoccer%28VisualStudioCode%29/resources/flagResources/banderaCamerun.jpg" width="40"/> Camerún</td>
<td>⚡ Rayo</td><td>60</td><td>Electrocutado 3 s (sin salto, 50 % de velocidad)</td><td>Recto con zigzag</td>
</tr>
<tr>
<td><img src="DOPOSoccer%28VisualStudioCode%29/resources/flagResources/banderaNigeria.jpg" width="40"/> Nigeria</td>
<td>🌪️ Tornado</td><td>40</td><td>Inconsciente 3 s (lanzado al aire)</td><td>Rasante, rebotando bajo</td>
</tr>
<tr>
<td><img src="DOPOSoccer%28VisualStudioCode%29/resources/flagResources/banderaEstadosUnidos.jpg" width="40"/> Estados Unidos</td>
<td>🎭 Ilusión</td><td>30</td><td>Confusión 2.5 s</td><td>El real va recto + 7 balones falsos en abanico</td>
</tr>
<tr>
<td><img src="DOPOSoccer%28VisualStudioCode%29/resources/flagResources/banderaAlemania.jpg" width="40"/> Alemania</td>
<td>🔥 Bola de Fuego</td><td>45</td><td>Quemado 3 s (−5 de vida por segundo)</td><td>Recto, 1000 px/s, poca gravedad</td>
</tr>
</table>

> 💥 **Daño real** = Daño del tiro × multiplicador de patada del tirador.
> Ejemplo del enunciado: Camerún con Kick 5 → 60 × 1,4 = **84** de daño.

Cada país tiene además su propia **aura**, **estela del balón** y **partículas** (chispas, llamas, humo, estrellas…), dibujadas a ~60 FPS.

---

## 🤖 Máquina: perfiles de IA

La máquina usa el **patrón Estrategia**: una clase abstracta `MachineBrain` y una subclase por perfil.

| Perfil | Reacción | Estilo de juego |
|---|:---:|---|
| 🥴 **Torpe** | 0.4–0.8 s | Decide al azar: moverse, saltar o patear. |
| ⚔️ **Ofensiva** | 0.14 s | Se pone detrás del balón, empuja hacia el arco rival y suelta el poder apenas se llena. |
| 🛡️ **Defensiva** | 0.18 s | Cuida su zona, despeja y tapa balones altos; guarda el poder para el despeje. |
| 🧠 **Experta** | 0.08 s | Combina a la Ofensiva y la Defensiva según el marcador, el tiempo y la posición del balón; esquiva la bomba y los tiros de poder. |

---

## 🛒 Tienda, inventario y mejoras

### 💰 Monedas
| Resultado | Monedas |
|---|:---:|
| 🏆 Victoria | 100 |
| 🤝 Empate | 25 |
| 😓 Derrota | 25 |

### 🧑‍🎤 Personajes (14 en total)

- **Base (gratis):** Álvaro Uribe, Pibe Valderrama y Rigoberto Urán.
- **De tienda:** Aurelio (300), Luis Alfonso (350), Shakira (400), Pedro El Escamoso (450), Padre Diego Jaramillo (475), Westcol (500), Betty La Fea (535), El Man Es German (550), Feid (575), Diomedes Díaz (600) y Pablo Escobar (650).

La tienda y el inventario usan un **carrusel animado** (flechas, rueda del mouse, clic o teclado), con sellos de **ADQUIRIDO**, **COMPRADO** y **BASE**.

### 📈 Mejora de estadísticas

| Estadística | Qué mejora |
|---|---|
| 🏃 Velocidad | Rapidez al correr |
| 🦘 Salto | Altura del salto |
| 🦶 Patada | Daño de patadas y tiros de poder |
| ❤️ Vida | Vida máxima |

Cada nivel (1 a 10) da **+10 %** sobre el valor base. El precio empieza en **500** monedas y **se duplica** en cada nivel (500 → 1000 → 2000…).

---

## 💾 Guardar y abrir partido

- Durante la **pausa** aparecen los botones **Guardar**, **Abrir** y **Salir**.
- Se guarda **todo** el estado: marcador, reloj, posiciones, vida, poder, efectos, tiros en vuelo, balones falsos, la mecha de la bomba y hasta el cerebro de la máquina.
- Los archivos usan la extensión **`.hsoccer`** y solo los puede abrir el **mismo usuario** que los guardó.
- 🔒 Un partido **paga una sola vez**: abrir dos veces el mismo archivo y ganarlo no duplica las monedas.

---

## 🖥️ Resolución de la cancha

En **Detalles del partido**, debajo de *Por tiempo* y *Por goles*, la lista **Resolución** ofrece las tres resoluciones de la cancha: **1024 × 640** (pequeña), **1280 × 800** (mediana) y **1536 × 960** (grande). Al pulsar **PLAY**, la ventana toma ese tamaño y todo (cancha, jugadores, HUD y efectos) se escala sin deformarse. Si una resolución no cabe en la pantalla, la lista lo indica y la ventana se reduce con la misma proporción. La ventana también se puede maximizar o redimensionar a mano.

---

## 🏁 Resultado del partido

Al terminar (por goles, por tiempo, en muerte súbita o por rendición) aparece **MATCH RESULTS**:
- 🏆 El **ganador en el podio**, en su pose de patada.
- 📊 El **marcador**, el tipo de partido y el estadio.
- 🪙 Las **monedas ganadas contándose** hasta su valor, el total del perfil, las victorias y la racha.
- 🔁 **REPLAY** (o `Enter`): **revancha** con la misma configuración (contra la máquina, el mismo rival). **MENU** (o `Esc`): volver al menú.

---

## 🗺️ Flujo de pantallas

```
Inicio → Registro → Menú principal
                      ├── 🛒 Tienda / 🎒 Inventario / 📈 Mejoras
                      ├── 📂 Abrir partido
                      └── 👥 PvP / 🤖 PvM
                             → Personaje → País → Jugadores → Estadio → Detalles del partido → ⚽ ¡A jugar! → 🏁 Resultados
```

<div align="center">

| Registro | Menú principal |
|:---:|:---:|
| <img src="DOPOSoccer%28VisualStudioCode%29/resources/layerResources/Imagen_Capa_1_1.jpg" width="380"/> | <img src="DOPOSoccer%28VisualStudioCode%29/resources/layerResources/Imagen_Capa_2.jpg" width="380"/> |
| **Selección de personaje** | **Selección de estadio** |
| <img src="DOPOSoccer%28VisualStudioCode%29/resources/layerResources/Imagen_Capa_4.jpg" width="380"/> | <img src="DOPOSoccer%28VisualStudioCode%29/resources/layerResources/Imagen_Capa_5.jpg" width="380"/> |

</div>

### 🏟️ Estadios
Amazónico · Futuro · Super · Templo del Torneo · Prehistórico · Cafetero · Marioverso · Magos

### ⚽ Balones
**Clásico** · **Baloncesto** · **Bomba** 💣 (explota y aturde a quien esté cerca)

---

## 🧠 Arquitectura del Proyecto

El proyecto sigue una **arquitectura por capas**, donde cada capa solo conoce a la que tiene debajo:

```
┌──────────────────────────────┐
│  🖥️  presentation  (Swing)    │  Pantallas, sprites, HUD, partículas
└──────────────┬───────────────┘
               │ solo a través de la fachada HeadSoccer
┌──────────────▼───────────────┐      ┌──────────────────────────────┐
│  ⚙️  domain  (lógica y física)│◄─────│  💾  persistence  (archivos)  │
└──────────────────────────────┘      └──────────────────────────────┘
```

### ⚙️ `domain`
Lógica y física del juego. **No conoce Swing, ni rutas de imágenes, ni archivos.**
- `HeadSoccer`: la **fachada**, única puerta de entrada para la interfaz.
- `Match`, `Player`, `Character`, `PlayerStats`, `Profile`, `ScoreBoard`, `Timer`, `Stadium`, `Goal`.
- Balones: `Ball` → `Soccer`, `Basket`, `Bomb`, más `DecoyBall` (balones falsos).
- Poderes: `Skill` → `Shrink`, `BlueAura`, `Lightning`, `Tornado`, `Illusion`, `FireBall`.
- Efectos: `StatusEffect` → `Shrunk`, `Push`, `Electrocuted`, `Unconscious`, `Confusion`, `Burned`.
- IA: `MachineBrain` → `ClumsyBrain`, `OffensiveBrain`, `DefensiveBrain`, `ExpertBrain`.
- Persistencia abstracta: interfaces `ProfileRepository` y `MatchRepository`, más `SavedMatch`.
- Errores: `DOPOSoccerException` (mensajes en español como constantes) y `Log`.

### 💾 `persistence`
Implementa las interfaces del dominio con **serialización de Java**:
- `FileProfileRepository` → `profilesData/perfiles.dat`
- `FileMatchRepository` → un archivo `.hsoccer` por partido

### 🖥️ `presentation`
Interfaz en **Java Swing** con `CardLayout`. Ventana **redimensionable** (base 1024×640) en la que todo se escala proporcionalmente: pantallas, carrusel, tarjetas, HUD, sprites de personajes, íconos y efectos visuales.

---

## 🧩 Patrones y principios aplicados

- 🏛️ **Fachada:** la presentación solo habla con `domain.HeadSoccer`.
- ♟️ **Estrategia:** tiros de poder (`Skill`), efectos (`StatusEffect`) y perfiles de IA (`MachineBrain`).
- 🏭 **Fábrica:** cada `Skill` crea su efecto (`createEffect()`) y la fachada crea el cerebro de la máquina.
- 🧱 **Composición:** la IA Experta reutiliza a la Ofensiva y a la Defensiva.
- 🔌 **Inversión de dependencias:** el dominio define los repositorios y la persistencia los implementa.
- ➕ **Abierto/Cerrado:** agregar un país, un efecto o un perfil de IA **no** obliga a tocar `Match` ni `Player`.

---

## 📁 Estructura del Repositorio

```
HeadSoccer/
├── 📄 DOPOSoccer 2026-2.pdf            # Enunciado
├── 🧩 ProyectoFinal(DOPOSoccer).asta   # Diagrama UML (Astah)
├── 📚 Retrospectiva/                   # Documentación final (PDF) y sus capturas
│   ├── DOPOSoccerException.MurilloI-OyuelaM.pdf
│   ├── DiagramasDeEscenario.MurilloI-OyuelaM.pdf
│   ├── MiniCiclosDOPOSoocer.MurilloI-OyuelaM.pdf
│   ├── ResourcesDOPOSoccerException/   # 28 capturas, una por excepción
│   └── ResourcesDiagramasEscenario/    # 14 capturas del juego por diagrama
└── 📂 DOPOSoccer(VisualStudioCode)/
    ├── src/
    │   ├── domain/          # Lógica, física, poderes, efectos e IA
    │   ├── persistence/     # Archivos de perfiles y partidos
    │   ├── presentation/    # Interfaz Swing
    │   └── test/            # Pruebas JUnit 4
    ├── resources/
    │   ├── characterResources/  # 6 poses por personaje
    │   ├── flagResources/       # Banderas
    │   ├── iconsResources/      # Íconos de poderes, estadísticas, moneda y sellos
    │   ├── layerResources/      # Fondos de pantallas y estadios
    │   └── Musica/              # Música del lobby y del partido, gol y canción de cada personaje
    ├── lib/                 # JUnit, Hamcrest y JaCoCo
    ├── bin/                 # Clases compiladas
    ├── DOPOSoccer(25).jar   # Ejecutable para Java 25
    └── DOPOSoccer(21).jar   # Ejecutable para Java 21
```

---

## ⚙️ Cómo ejecutar el proyecto

### 📋 Requisitos
- ☕ **JDK 21** o superior para `DOPOSoccer(21).jar`; **JDK 25** o superior para `DOPOSoccer(25).jar` y `bin/` (compilados con Java 25).
- 🪟 Los comandos de abajo usan `;` como separador del classpath (Windows). En Linux/macOS cambia `;` por `:`.

### ▶️ Opción rápida: el `.jar`
```sh
cd "DOPOSoccer(VisualStudioCode)"
java -jar "DOPOSoccer(21).jar"
```

### 🔨 Compilar y ejecutar desde el código
```sh
cd "DOPOSoccer(VisualStudioCode)"
javac -encoding UTF-8 -d bin -cp "lib/*" src/domain/*.java src/persistence/*.java src/presentation/*.java src/test/*.java
java -cp bin presentation.HeadSoccerGUI
```

### 🧪 Ejecutar las pruebas
```sh
java -cp "bin;lib/*" org.junit.runner.JUnitCore test.HeadSoccerCycle1Test test.HeadSoccerCycle2Test test.HeadSoccerCycle3Test test.HeadSoccerCharacterBank test.HeadSoccerHealthTest test.HeadSoccerPowerTest test.HeadSoccerSkillTest test.HeadSoccerEffectTest test.HeadSoccerVisualTest test.HeadSoccerShopTest test.HeadSoccerMatchSettingsTest test.HeadSoccerSuddenDeathTest test.HeadSoccerPlayerCollisionTest test.HeadSoccerUpgradeTest test.HeadSoccerMachineTest test.HeadSoccerLogTest test.HeadSoccerSaveTest test.HeadSoccerSideTest
```

---

## 🧪 Pruebas

**18 clases de prueba y 277 pruebas**, todas en verde ✅ (`OK (277 tests)`). Cobertura del dominio: **91 %** de instrucciones y **81 %** de ramas (reporte JaCoCo en `coverage/index.html`).

| Suite | Qué valida |
|---|---|
| `HeadSoccerCycle1/2/3Test` | Ciclos principales del partido |
| `HeadSoccerCharacterBank` | Catálogo de personajes |
| `HeadSoccerHealthTest` | Vida, daño y estadísticas |
| `HeadSoccerPowerTest` | Barra de poder y aura |
| `HeadSoccerSkillTest` | Tiros de poder por país |
| `HeadSoccerEffectTest` | Efectos sobre el rival |
| `HeadSoccerVisualTest` | Íconos, partículas y descripciones |
| `HeadSoccerShopTest` | Tienda, inventario y archivo de perfiles |
| `HeadSoccerMatchSettingsTest` | Configuración del partido, resoluciones y revancha |
| `HeadSoccerSuddenDeathTest` | Muerte súbita |
| `HeadSoccerPlayerCollisionTest` | Choque entre jugadores |
| `HeadSoccerUpgradeTest` | Mejora de estadísticas |
| `HeadSoccerMachineTest` | Perfiles de IA |
| `HeadSoccerLogTest` | Registro de errores |
| `HeadSoccerSaveTest` | Guardar y abrir partido |
| `HeadSoccerSideTest` | Lados de la cancha |

---

## 🪵 Manejo de errores

- 🙋 El **usuario** solo ve mensajes claros en **español** (cuadros de diálogo con las constantes de `DOPOSoccerException`).
- 👨‍💻 Los **programadores** encuentran el detalle técnico (clase, mensaje y traza) en `logs/headsoccer.log`, con rotación automática (1 MB, 3 archivos).
- 🛟 Un manejador global atrapa cualquier error inesperado sin cerrar el juego.

---

## 📚 Retrospectiva y documentación

La carpeta [`Retrospectiva/`](Retrospectiva) reúne la documentación final del proyecto en PDF, con capturas tomadas del juego real.

| Documento | Contenido |
|---|---|
| 🚨 [DOPOSoccerException](Retrospectiva/DOPOSoccerException.MurilloI-OyuelaM.pdf) | Las **28 excepciones** que lanza el juego, en el orden en que se usa: el mensaje exacto, qué hizo el usuario para provocarla, dónde se lanza y dónde se atrapa, si se ve en un diálogo y qué prueba la cubre. |
| 🔀 [Diagramas de escenario](Retrospectiva/DiagramasDeEscenario.MurilloI-OyuelaM.pdf) | Explicación de los **11 diagramas de secuencia** del modelo en Astah: qué los dispara, los participantes, el flujo paso a paso y los fragmentos `alt`, `opt` y `loop`. |
| 🔁 [Mini-ciclos](Retrospectiva/MiniCiclosDOPOSoocer.MurilloI-OyuelaM.pdf) | Los **11 mini-ciclos** de desarrollo: las clases de cada uno, su prueba de aceptación y su relación con la planeación inicial. |

### 🔁 Mini-ciclos de desarrollo

| # | Mini-ciclo | Prueba de aceptación |
|:---:|---|---|
| | **Bloque 1 · Presentación – Dominio** | |
| 1 | Arquitectura base, portada, registro y reglas del partido | `HeadSoccerCycle1Test` |
| 2 | Personajes, estadísticas y controles simultáneos | `HeadSoccerCycle2Test` |
| 3 | Balones polimórficos, patada, cabeceo, goles y aturdimiento | `HeadSoccerCycle3Test` |
| 4 | Configuración del partido y muerte súbita | `HeadSoccerSuddenDeathTest` |
| 5 | Vida, daño y nocaut | `HeadSoccerHealthTest` |
| 6 | Barra de poder, tiros de poder y efectos por país | `HeadSoccerSkillTest` |
| 7 | Tienda, inventario y mejora de estadísticas | `HeadSoccerShopTest` |
| 8 | Jugador vs Máquina (4 perfiles de IA) | `HeadSoccerMachineTest` |
| | **Bloque 2 · Dominio – Persistencia** | |
| 9 | Perfiles persistentes | `HeadSoccerShopTest` |
| 10 | Registro de errores (log) | `HeadSoccerLogTest` |
| 11 | Salvar y abrir partido | `HeadSoccerSaveTest` |

### 📸 Capturas de la retrospectiva

<div align="center">

| ¡Gol! | Tiro de poder en vuelo |
|:---:|:---:|
| <img src="Retrospectiva/ResourcesDiagramasEscenario/03_resolucion_de_gol.png" width="380"/> | <img src="Retrospectiva/ResourcesDiagramasEscenario/02b_tiro_de_poder_en_vuelo.png" width="380"/> |
| **Fin del partido y pago** | **Excepción: perfil sin nombre** |
| <img src="Retrospectiva/ResourcesDiagramasEscenario/08_fin_del_partido_y_pago.png" width="380"/> | <img src="Retrospectiva/ResourcesDOPOSoccerException/01_INVALID_USERNAME.png" width="380"/> |

</div>

---

## 🔧 Posibles mejoras futuras

- 🌐 Modo multijugador en red.
- 🔊 Efectos de sonido para patadas, golpes y tiros de poder (hoy suenan la música y el gol).
- 🌎 Más países, poderes y efectos (la arquitectura ya está lista para agregarlos).
- 🏅 Tabla de clasificación entre perfiles.
- 🎮 Soporte para control (gamepad).

---

## 👨‍💻 Autores

Proyecto desarrollado por:

- **Andrés Oyuela**, andres.oyuela-m@mail.escuelaing.edu.co
- **Santiago Murillo**, santiago.murillo-i@mail.escuelaing.edu.co

---

## 📌 Conclusión

**DOPOSoccer** combina física de juego, poderes por país, inteligencia artificial y una economía de monedas sobre una arquitectura por capas limpia. Su diseño con fachada, estrategias y repositorios permite crecer (nuevos países, efectos o perfiles de IA) sin modificar el núcleo del juego.

<div align="center">

### ⚽ ¡Que ruede el balón! ⚽

</div>
