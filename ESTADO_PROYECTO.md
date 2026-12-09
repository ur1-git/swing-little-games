# Estado de JuegosSwing

La plataforma Swing ya tiene implementados los requisitos de código del enunciado y el extra en JavaScript. El catálogo abre cuatro juegos Java y una mazmorra JavaScript. Cada partida dibuja su zona de juego, muestra el nombre elegido y tiene un marcador. Queda preparar y ensayar la exposición.

## Pasos completados

- [x] Crear la aplicación Java Swing con el punto de entrada en [Lanzador.java](src/juegos/Lanzador.java) y un proyecto de Eclipse configurado para Java 8.
- [x] Crear el menú de selección con paneles Swing. Cada tarjeta se abre desde su imagen o desde «Jugar». [Friv, referencia del enunciado](https://www.friv.com/?play-juegos)
- [x] Pedir el nombre y mostrar una opción de juego antes de abrir cada partida. El nombre admite de 1 a 24 caracteres y se recuerda mientras el catálogo sigue abierto.
- [x] Mostrar en cada partida el nombre del jugador y su puntuación en [Marcador.java](src/juegos/Marcador.java).
- [x] Dibujar con formas simples las cuatro zonas de juego. Tres en raya y Parejas usan [TableroCuadricula.java](src/juegos/TableroCuadricula.java), que dibuja las casillas y permite escogerlas con el ratón o con las flechas y Enter o espacio.
- [x] Generar por código la cabecera y las imágenes de las tarjetas. [Imagenes.java](src/juegos/Imagenes.java) también admite PNG en `imagenes/`.
- [x] Compilar para Java 8 y probar las ventanas Swing. La comprobación abrió los cuatro juegos desde el catálogo y ejercitó la configuración, el nombre, las jugadas, los marcadores y el reinicio.
- [x] Integrar Cripta del Ocaso como quinta tarjeta. La ventana [Mazmorra.java](src/juegos/Mazmorra.java) muestra los fotogramas de [juego.js](mazmorra/juego.js) y le transmite el teclado y el ratón.

## Estado por juego

| Juego | Ajuste antes de jugar | Qué dibuja el tablero | Puntuación |
| --- | --- | --- | --- |
| [Snake](src/juegos/Snake.java) | Tres velocidades que cambian el intervalo del temporizador | Serpiente, comida y resultado | Un punto por comida. Se reinicia en cada partida |
| [Tres en raya](src/juegos/TresEnRaya.java) | Máquina fácil al azar o normal, que busca ganar, bloquear o tomar el centro antes de elegir al azar | Casillas, fichas X y O y línea ganadora resaltada | Victorias del jugador acumuladas mientras la ventana siga abierta |
| [Parejas](src/juegos/Parejas.java) | Tableros de 4, 6 u 8 parejas | Cartas ocultas, levantadas y acertadas | Un punto por pareja. Los intentos se muestran aparte |
| [Adivina el número](src/juegos/Adivina.java) | Dificultad de 10, 7 o 5 intentos | Escala de 1 a 100, intervalo posible y marcador del último intento o del resultado | Al acertar, un punto por intento que quedaba, incluido el del acierto |
| [Cripta del Ocaso](mazmorra/juego.js) | Nombre del jugador | Mazmorra en primera persona con paredes texturizadas, antorchas y grano | Guardianes derrotados |

### Cripta del Ocaso

Pulsa **Enter** para empezar, **WASD** para moverte y usa el ratón o las flechas izquierda y derecha para mirar. El clic izquierdo ataca y mantener pulsado el derecho bloquea. Un golpe bloqueado cuesta un punto de aguante. Si levantas la guardia en los últimos 180 ms antes del impacto, haces un parry perfecto que aturde al guardián sin gastar aguante. Recuperas un punto cada tres segundos, hasta un máximo de tres. Recoge las pociones caminando sobre ellas cuando te falte vida. Derrota a los cuatro guardianes y cruza el sello de la última sala. **Esc** pausa y libera el ratón.

## Pasos pendientes

- [ ] Preparar y ensayar la presentación de 15 a 20 minutos con una demostración y una revisión del código. El enunciado permite utilizar herramientas de IA para las diapositivas.
- [ ] Comprobar la demostración en el equipo que se usará en clase, con su JDK, resolución y teclado.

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

La quinta tarjeta usa el Node.js incluido en `runtime/` cuando está disponible. Si se ejecuta desde el código fuente sin esa carpeta, busca `node` en el PATH.

### Distribución con Node.js incluido

Descomprime el paquete correspondiente al equipo y abre `iniciar.sh` en Linux x64 o `iniciar.cmd` en Windows x64. El paquete contiene el JAR, la mazmorra, el ejecutable oficial de Node.js y su licencia. El equipo necesita Java 8 o posterior. El paquete se puede utilizar sin internet.

Para generar estos paquetes desde el repositorio, usa Python 3 y un JDK con soporte de `javac --release 8`:

```sh
python3 empaquetar.py linux-x64
python3 empaquetar.py win-x64
```

Los archivos se generan en `dist/`. El script descarga la distribución oficial y comprueba su SHA-256. Si ya tienes el archivo oficial, puedes pasar su ruta con `--archivo-node`.
