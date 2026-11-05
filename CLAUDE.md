# Guía del Proyecto HeadSoccer


## Antes de cambiar la estructura

- Consulta el MCP `graphify` (repositorio `SteevenOyuela/HeadSoccer`) antes de proponer cambios
  estructurales: `query_graph` para entender cómo funciona algo, `graphify_find` para ubicar
  definiciones, `graphify_callers` / `graphify_callees` e `graphify_impact` para medir el alcance.
- El índice refleja el último commit indexado de `main`; si el resultado parece desactualizado,
  lee el archivo actual.

## Ramas

- La rama principal del proyecto es `main`, pero se utiliza la rama `Andres` para desarrollo y pruebas de nuevas funcionalidades.

## Compilar, probar y ejecutar

No hay Maven ni Gradle: las dependencias están en `lib/` (JUnit 4.13.2, Hamcrest 1.3, JaCoCo).
Ejecuta desde `HeadSoccer(VisualStudioCode)/`. En Windows el separador del classpath es `;`
(en Linux/macOS usa `:`). Compila en `out/` (no en `bin/`, que está versionado) y no subas `out/`.

```bash
javac -encoding UTF-8 -d out -cp "lib/*" $(find src -name "*.java")
```

```bash
java -cp "out;lib/*" org.junit.runner.JUnitCore test.HeadSoccerCycle1Test
```

```bash
java -cp "out;lib/*" presentation.HeadSoccerGUI
```

Cobertura con JaCoCo (reporte HTML en `out/coverage/index.html`):

```bash
java -javaagent:lib/jacocoagent.jar=destfile=out/jacoco.exec -cp "out;lib/*" org.junit.runner.JUnitCore test.HeadSoccerCycle1Test
```

```bash
java -jar lib/jacococli.jar report out/jacoco.exec --classfiles out/domain --sourcefiles src --html out/coverage
```

Al agregar una clase de pruebas nueva, añádela a la línea de `JUnitCore` (acepta varias clases).

## Pruebas (mini-ciclos)

- JUnit 4 (`org.junit.Test`, `@Before`), en `src/test`, paquete `test`, una clase por ciclo:
  `HeadSoccerCycle<N>Test`.
- Nombres con la forma `should<Resultado>When<Condición>`.
- Prueba el dominio, no la GUI. Para los casos de error usa `try { ...; fail(); } catch (POOBSoccerException e)`
  y compara el mensaje con la constante.
- Flujo por ciclo: usa la skill `tdd-workflow` (prueba que falla → implementación mínima →
  refactor) y deja todas las pruebas en verde antes de hacer commit.
- Revisión antes de un PR: `/code-review` para errores y `/simplify` para acoplamiento y limpieza.

## Pautas de diseño UI (Swing)

Define los estados y la jerarquía tipográfica de un componente antes de programar la vista.

- **Paleta de menús y HUD:** primario azul oscuro `#1E293B`, superficies neutras claras
  (`#F8FAFC`, `#E2E8F0`), texto `#0F172A` sobre claro y `#F8FAFC` sobre oscuro, un acento claro
  para acciones (p. ej. `#38BDF8`). Centraliza los colores y fuentes en constantes (una clase de
  tema en `presentation`), no en literales repartidos por el código.
- **Escena de juego:** la cancha (cielo, gradas, césped) puede usar colores vivos; la paleta
  corporativa aplica a menús, HUD y diálogos.
- **Espaciado:** márgenes y rellenos en múltiplos de 8 px (8, 16, 24, 32…), incluidos
  `EmptyBorder` y los huecos de `GridLayout`/`BorderLayout`.
- **Esquinas redondeadas:** Swing no tiene `border-radius`; dibújalas en `paintComponent` con
  `RoundRectangle2D` (radio 8 o 16) y antialiasing, o con un `Border` propio. Borde sutil de 1 px.
- **Estados:** normal, hover, pressed/active y disabled para cada botón. Implementa hover con
  `MouseListener` o con `getModel().isRollover()` / `isPressed()` al pintar, y disabled con
  `setEnabled(false)` más un color atenuado.
- **Tipografía:** define una escala (p. ej. título 32, subtítulo 20, cuerpo 14, etiqueta 12) y úsala
  desde las constantes del tema.

