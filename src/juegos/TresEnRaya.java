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
    private static final int[][] LINEAS = {
        {0, 1, 2}, {3, 4, 5}, {6, 7, 8},
        {0, 3, 6}, {1, 4, 7}, {2, 5, 8},
        {0, 4, 8}, {2, 4, 6}
    };

    private final char[] casillas = new char[9];
    private final JLabel estado = new JLabel("Tu turno (X)", SwingConstants.CENTER);
    private final Random azar = new Random();
    private final boolean maquinaFacil;
    private final Marcador marcador;
    private final Tablero tablero = new Tablero();
    private int[] lineaGanadora;
    private boolean terminada;
    private int victorias;

    public TresEnRaya() {
        this("Invitado", false);
    }

    TresEnRaya(String jugador, boolean maquinaFacil) {
        this.maquinaFacil = maquinaFacil;
        marcador = new Marcador(jugador, "Victorias");
        setTitle("Tres en raya");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));

        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.add(marcador, BorderLayout.NORTH);
        cabecera.add(estado, BorderLayout.SOUTH);
        add(cabecera, BorderLayout.NORTH);

        getRootPane().setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        add(tablero, BorderLayout.CENTER);

        JPanel sur = new JPanel(new FlowLayout(FlowLayout.CENTER));
        JButton reiniciar = new JButton("Nueva partida");
        reiniciar.addActionListener(e -> reiniciar());
        sur.add(reiniciar);
        add(sur, BorderLayout.SOUTH);

        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(null);
    }

    private void jugar(int pos) {
        if (terminada || casillas[pos] != 0) {
            return;
        }

        casillas[pos] = 'X';
        if (!comprobarFin('X')) {
            casillas[elegirJugadaMaquina()] = 'O';
            comprobarFin('O');
        }
    }

    private int elegirJugadaMaquina() {
        if (!maquinaFacil) {
            int jugada = buscarJugada('O');
            if (jugada == -1) jugada = buscarJugada('X');
            if (jugada != -1) return jugada;
            if (casillas[4] == 0) return 4;
        }

        List<Integer> libres = new ArrayList<>();
        for (int i = 0; i < casillas.length; i++) {
            if (casillas[i] == 0) libres.add(i);
        }
        return libres.get(azar.nextInt(libres.size()));
    }

    /** Devuelve la casilla libre que completa dos fichas iguales en línea, o -1. */
    private int buscarJugada(char ficha) {
        for (int[] linea : LINEAS) {
            int cuenta = 0;
            int vacia = -1;
            for (int pos : linea) {
                if (casillas[pos] == ficha) cuenta++;
                else if (casillas[pos] == 0) vacia = pos;
            }
            if (cuenta == 2 && vacia >= 0) return vacia;
        }
        return -1;
    }

    private boolean comprobarFin(char ficha) {
        for (int[] linea : LINEAS) {
            if (casillas[linea[0]] == ficha
                    && casillas[linea[1]] == ficha
                    && casillas[linea[2]] == ficha) {
                terminada = true;
                lineaGanadora = linea;
                if (ficha == 'X') {
                    marcador.mostrar(++victorias);
                    estado.setText("¡Has ganado!");
                } else {
                    estado.setText("Gana la máquina");
                }
                return true;
            }
        }

        for (char casilla : casillas) {
            if (casilla == 0) return false;
        }
        terminada = true;
        estado.setText("Empate");
        return true;
    }

    private void reiniciar() {
        Arrays.fill(casillas, (char) 0);
        lineaGanadora = null;
        terminada = false;
        estado.setText("Tu turno (X)");
        tablero.repaint();
        tablero.requestFocusInWindow();
    }

    private class Tablero extends TableroCuadricula {
        private static final long serialVersionUID = 1L;

        Tablero() {
            super(3, 3, 112);
        }

        @Override
        protected void pulsar(int posicion) {
            jugar(posicion);
        }

        @Override
        protected void pintarCasilla(Graphics2D g, int posicion, int ancho, int alto) {
            boolean ganadora = lineaGanadora != null && (posicion == lineaGanadora[0]
                    || posicion == lineaGanadora[1] || posicion == lineaGanadora[2]);
            g.setColor(ganadora ? new Color(200, 237, 211) : Color.WHITE);
            g.fillRoundRect(3, 3, ancho - 6, alto - 6, 18, 18);

            int radio = Math.min(ancho, alto) / 4;
            int x = ancho / 2 - radio;
            int y = alto / 2 - radio;
            int lado = radio * 2;
            g.setStroke(new BasicStroke(6, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            if (casillas[posicion] == 'X') {
                g.setColor(new Color(174, 49, 64));
                g.drawLine(x, y, x + lado, y + lado);
                g.drawLine(x + lado, y, x, y + lado);
            } else if (casillas[posicion] == 'O') {
                g.setColor(new Color(37, 91, 174));
                g.drawOval(x, y, lado, lado);
            }
        }
    }
}
