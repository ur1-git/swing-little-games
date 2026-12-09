# Estado de JuegosSwing

La plataforma Swing ya tiene implementados los requisitos de código del enunciado. El catálogo abre cuatro juegos con configuración previa. Cada partida dibuja su zona de juego, muestra el nombre elegido y tiene un marcador. Queda preparar y ensayar la exposición.

## Pasos completados

- [x] Crear la aplicación Java Swing con el punto de entrada en [Lanzador.java](src/juegos/Lanzador.java) y un proyecto de Eclipse configurado para Java 8.
- [x] Crear el menú de selección con paneles Swing. Cada tarjeta se abre desde su imagen o desde «Jugar». [Friv, referencia del enunciado](https://www.friv.com/?play-juegos)
- [x] Pedir el nombre y mostrar una opción de juego antes de abrir cada partida. El nombre admite de 1 a 24 caracteres y se recuerda mientras el catálogo sigue abierto.
- [x] Mostrar en cada partida el nombre del jugador y su puntuación en [Marcador.java](src/juegos/Marcador.java).
- [x] Dibujar con formas simples las cuatro zonas de juego. Tres en raya y Parejas usan [TableroCuadricula.java](src/juegos/TableroCuadricula.java), que dibuja las casillas y permite escogerlas con el ratón o con las flechas y Enter o espacio.
- [x] Generar por código la cabecera y las imágenes de las tarjetas. [Imagenes.java](src/juegos/Imagenes.java) también admite PNG en `imagenes/`.
- [x] Compilar para Java 8 y probar las ventanas Swing. La comprobación abrió los cuatro juegos desde el catálogo y ejercitó la configuración, el nombre, las jugadas, los marcadores y el reinicio.

## Estado por juego

| Juego | Ajuste antes de jugar | Qué dibuja el tablero | Puntuación |
| --- | --- | --- | --- |
| [Snake](src/juegos/Snake.java) | Tres velocidades que cambian el intervalo del temporizador | Serpiente, comida y resultado | Un punto por comida. Se reinicia en cada partida |
| [Tres en raya](src/juegos/TresEnRaya.java) | Máquina fácil al azar o normal, que busca ganar, bloquear o tomar el centro antes de elegir al azar | Casillas, fichas X y O y línea ganadora resaltada | Victorias del jugador acumuladas mientras la ventana siga abierta |
| [Parejas](src/juegos/Parejas.java) | Tableros de 4, 6 u 8 parejas | Cartas ocultas, levantadas y acertadas | Un punto por pareja. Los intentos se muestran aparte |
| [Adivina el número](src/juegos/Adivina.java) | Dificultad de 10, 7 o 5 intentos | Escala de 1 a 100, intervalo posible y marcador del último intento o del resultado | Al acertar, un punto por intento que quedaba, incluido el del acierto |

## Pasos pendientes

- [ ] Preparar y ensayar la presentación de 15 a 20 minutos con una demostración y una revisión del código. El enunciado permite utilizar herramientas de IA para las diapositivas.
- [ ] Comprobar la demostración en el equipo que se usará en clase, con su JDK, resolución y teclado.
- [ ] Opcional. Añadir una parte en JavaScript cuando se hayan cubierto los requisitos obligatorios. El enunciado valora ese extra y permite presentarlo sin una revisión detallada del código.

### Guion de ensayo de 17 minutos

| Tiempo | Demostración o revisión |
| --- | --- |
| 2 min | Abrir el catálogo, introducir el nombre y seleccionar una opción. Mostrar dónde aparece el marcador. |
| 6 min | Demostrar Snake, Tres en raya y Parejas. Explicar cómo cambia cada partida al elegir otra velocidad, dificultad o número de cartas. |
| 7 min | Seguir un clic desde `Lanzador.configurar` hasta el constructor del juego. En `TableroCuadricula.paintComponent`, señalar cómo se dibuja el estado y cómo una pulsación se traduce en una casilla. Comparar el temporizador repetitivo de Snake con el de un solo disparo de Parejas. |
| 2 min | Explicar cómo se actualiza la puntuación, cuándo termina cada partida demostrada y qué conserva el botón «Nueva partida». Prepararse también para explicar el intervalo y el límite de intentos de Adivina. |

## Cómo ejecutarlo

Desde la raíz del proyecto, con un JDK y un escritorio disponibles:

```sh
mkdir -p bin
javac -encoding UTF-8 -d bin src/juegos/*.java
java -cp bin juegos.Lanzador
```
