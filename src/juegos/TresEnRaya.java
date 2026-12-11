package juegos;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Tres en raya: el jugador juega con X y la máquina con O. */
public class TresEnRaya extends JFrame {

    private static final long serialVersionUID = 1L;
    // Numeramos las casillas del 0 al 8 por filas. Aquí van las tres filas, las tres columnas y las dos diagonales.
    private static final int[][] LINEAS = {
        {0, 1, 2}, {3, 4, 5}, {6, 7, 8},
        {0, 3, 6}, {1, 4, 7}, {2, 5, 8},
        {0, 4, 8}, {2, 4, 6}
    };

    // En el array, 0 es una casilla vacía. Las otras opciones son X y O.
    private final char[] casillas = new char[9];
    // Esta etiqueta empieza con el turno de X y después anuncia victoria, derrota o empate.
    private final JLabel estado = new JLabel("Tu turno (X)", SwingConstants.CENTER);
    private final Random azar = new Random();
    // El catálogo convierte la opción del desplegable a true o false al abrir la partida.
    private final boolean maquinaFacil;
    private final Marcador marcador;
    private final Tablero tablero = new Tablero();
    // Guardamos la línea para resaltarla al dibujar. Las victorias se acumulan en esta ventana.
    private int[] lineaGanadora;
    // Esta bandera bloquea jugadas hasta que el botón de reinicio la vuelve a poner en false.
    private boolean terminada;
    private int victorias;

    // Por defecto la máquina juega en modo normal.
    public TresEnRaya() {
        // El false elige la máquina normal. El nombre y la dificultad se pasan al constructor completo.
        this("Invitado", false);
    }

    TresEnRaya(String jugador, boolean maquinaFacil) {
        this.maquinaFacil = maquinaFacil;
        marcador = new Marcador(jugador, "Victorias");
        setTitle("Tres en raya");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));

        // Arriba van las victorias y el estado. En el centro se dibuja el tablero y abajo va el botón de reinicio.
        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.add(marcador, BorderLayout.NORTH);
        cabecera.add(estado, BorderLayout.SOUTH);
        add(cabecera, BorderLayout.NORTH);

        // Reservamos un borde vacío alrededor del contenido para que la cuadrícula no quede pegada a la ventana.
        getRootPane().setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        add(tablero, BorderLayout.CENTER);

        JPanel sur = new JPanel(new FlowLayout(FlowLayout.CENTER));
        JButton reiniciar = new JButton("Nueva partida");
        // La flecha registra qué hacer al pulsar el botón. reiniciar se llama cuando llega el evento.
        reiniciar.addActionListener(e -> reiniciar());
        sur.add(reiniciar);
        add(sur, BorderLayout.SOUTH);

        // Ajustamos la ventana al tablero y los controles, y guardamos ese tamaño como mínimo.
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(null);
    }

    private void jugar(int pos) {
        // El clic solo cuenta si la partida sigue abierta y la casilla está libre.
        if (terminada || casillas[pos] != 0) {
            return;
        }

        // Primero juega X. La máquina responde si todavía no hay victoria ni empate.
        casillas[pos] = 'X';
        // Si X ya cerró la partida, el bloque de la máquina se salta por completo.
        if (!comprobarFin('X')) {
            casillas[elegirJugadaMaquina()] = 'O';
            comprobarFin('O');
        }
    }

    private int elegirJugadaMaquina() {
        // En modo normal, la máquina intenta ganar, bloquear una X o tomar el centro, en ese orden.
        if (!maquinaFacil) {
            // Para saber si puede ganar, busca una línea con dos O. Para saber si debe bloquear, usa la misma búsqueda con X.
            int jugada = buscarJugada('O');
            if (jugada == -1) jugada = buscarJugada('X');
            if (jugada != -1) return jugada;
            // Con índices por filas, 4 queda justo en medio. Tomarlo deja varias líneas posibles para la máquina.
            if (casillas[4] == 0) return 4;
        }

        // En fácil, o cuando no hay una jugada especial en normal, elegimos al azar entre las casillas libres.
        List<Integer> libres = new ArrayList<>();
        for (int i = 0; i < casillas.length; i++) {
            if (casillas[i] == 0) libres.add(i);
        }
        // Elegimos un índice dentro de la lista de huecos. El valor que hay en esa posición es la casilla real.
        return libres.get(azar.nextInt(libres.size()));
    }

    /** Devuelve la casilla libre que completa dos fichas iguales en línea, o -1. */
    private int buscarJugada(char ficha) {
        for (int[] linea : LINEAS) {
            // Buscamos dos fichas del tipo indicado y un hueco dentro de la misma línea.
            int cuenta = 0;
            // Arrancamos sin hueco encontrado. Un índice válido reemplaza al -1 cuando encontramos un cero.
            int vacia = -1;
            for (int pos : linea) {
                if (casillas[pos] == ficha) cuenta++;
                else if (casillas[pos] == 0) vacia = pos;
            }
            // Dos fichas iguales y un hueco dejan exactamente una jugada para completar esa línea.
            if (cuenta == 2 && vacia >= 0) return vacia;
        }
        // Acabar el bucle sin devolver una casilla indica que no hay una jugada de ese tipo.
        return -1;
    }

    private boolean comprobarFin(char ficha) {
        for (int[] linea : LINEAS) {
            // Tres fichas iguales en una línea cierran la ronda. Solo las victorias de X suman al marcador.
            if (casillas[linea[0]] == ficha
                    && casillas[linea[1]] == ficha
                    && casillas[linea[2]] == ficha) {
                terminada = true;
                // Guardamos los tres índices para que el panel sepa qué casillas pintar en verde.
                lineaGanadora = linea;
                // La máquina también puede cerrar la ronda, pero el marcador lleva las victorias del jugador.
                if (ficha == 'X') {
                    marcador.mostrar(++victorias);
                    estado.setText("¡Has ganado!");
                } else {
                    estado.setText("Gana la máquina");
                }
                return true;
            }
        }

        // Si queda alguna casilla libre, la partida sigue. Con todas llenas y nadie en línea, hay empate.
        for (char casilla : casillas) {
            if (casilla == 0) return false;
        }
        terminada = true;
        // Haber agotado los huecos sin coincidencia deja el tablero completo y bloqueado hasta reiniciar.
        estado.setText("Empate");
        return true;
    }

    private void reiniciar() {
        // Vaciamos el tablero y volvemos al turno de X. El contador de victorias sigue acumulándose.
        Arrays.fill(casillas, (char) 0);
        // Al quitar la línea ganadora desaparece el fondo verde en el próximo dibujo.
        lineaGanadora = null;
        terminada = false;
        estado.setText("Tu turno (X)");
        tablero.repaint();
        // Tras pulsar «Nueva partida» puedes poner la siguiente ficha con el teclado.
        tablero.requestFocusInWindow();
    }

    private class Tablero extends TableroCuadricula {
        private static final long serialVersionUID = 1L;

        Tablero() {
            // La clase base pone la cuadrícula de 3 por 3 y se encarga del teclado y los clics.
            super(3, 3, 112);
        }

        @Override
        protected void pulsar(int posicion) {
            jugar(posicion);
        }

        @Override
        protected void pintarCasilla(Graphics2D g, int posicion, int ancho, int alto) {
            // Si esta casilla pertenece a la línea ganadora, pintamos su fondo de verde.
            boolean ganadora = lineaGanadora != null && (posicion == lineaGanadora[0]
                    || posicion == lineaGanadora[1] || posicion == lineaGanadora[2]);
            g.setColor(ganadora ? new Color(200, 237, 211) : Color.WHITE);
            // Reducimos ancho y alto en seis píxeles para dejar un margen de tres alrededor de la casilla.
            g.fillRoundRect(3, 3, ancho - 6, alto - 6, 18, 18);

            // Centramos ambas fichas con el mismo cuadrado de referencia. La X usa sus diagonales y la O su círculo interior.
            int radio = Math.min(ancho, alto) / 4;
            int x = ancho / 2 - radio;
            int y = alto / 2 - radio;
            int lado = radio * 2;
            // El trazo tiene seis píxeles de grosor con terminaciones redondas, tanto para la X como para la O.
            g.setStroke(new BasicStroke(6, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            if (casillas[posicion] == 'X') {
                g.setColor(new Color(174, 49, 64));
                g.drawLine(x, y, x + lado, y + lado);
                g.drawLine(x + lado, y, x, y + lado);
            } else if (casillas[posicion] == 'O') {
                g.setColor(new Color(37, 91, 174));
                // Los lados iguales del rectángulo de referencia hacen que el óvalo sea un círculo.
                g.drawOval(x, y, lado, lado);
            }
        }
    }
}
