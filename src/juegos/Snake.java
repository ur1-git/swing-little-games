package juegos;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.LinkedList;
import java.util.Random;
import javax.swing.AbstractAction;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;

/** Snake clásico. Se mueve con las flechas del teclado. */
public class Snake extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final int CELDAS = 20;
    private static final int TAM = 22;

    private final LinkedList<Point> serpiente = new LinkedList<>();
    private final Random azar = new Random();
    private final Marcador marcador;
    private final Tablero tablero = new Tablero();
    private final Timer timer;

    private Point comida;
    private int dx, dy;     // dirección actual
    private int ndx, ndy;   // dirección pedida con el teclado
    private int puntos;
    private boolean fin;

    public Snake() {
        this("Invitado", 120);
    }

    Snake(String jugador, int intervalo) {
        marcador = new Marcador(jugador, "Puntos");
        setTitle("Snake");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(5, 5));

        add(marcador, BorderLayout.NORTH);

        tablero.setPreferredSize(new Dimension(CELDAS * TAM, CELDAS * TAM));
        asociarDireccion(KeyEvent.VK_UP, 0, -1);
        asociarDireccion(KeyEvent.VK_DOWN, 0, 1);
        asociarDireccion(KeyEvent.VK_LEFT, -1, 0);
        asociarDireccion(KeyEvent.VK_RIGHT, 1, 0);
        add(tablero, BorderLayout.CENTER);

        JPanel sur = new JPanel(new FlowLayout(FlowLayout.CENTER));
        sur.add(new JLabel("Usa las flechas para moverte"));
        JButton reiniciar = new JButton("Nueva partida");
        reiniciar.addActionListener(e -> iniciar());
        sur.add(reiniciar);
        add(sur, BorderLayout.SOUTH);

        timer = new Timer(intervalo, e -> paso());

        // Paramos el temporizador al cerrar la ventana
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                timer.stop();
            }
        });

        setResizable(false);
        pack();
        setLocationRelativeTo(null);
        iniciar();
    }

    private void asociarDireccion(int tecla, int horizontal, int vertical) {
        tablero.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(tecla, 0), tecla);
        tablero.getActionMap().put(tecla, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent evento) {
                if ((horizontal != 0 && dx == 0) || (vertical != 0 && dy == 0)) {
                    ndx = horizontal;
                    ndy = vertical;
                }
            }
        });
    }

    private void iniciar() {
        serpiente.clear();
        serpiente.add(new Point(10, 10));
        serpiente.add(new Point(9, 10));
        serpiente.add(new Point(8, 10));
        dx = 1;
        dy = 0;
        ndx = 1;
        ndy = 0;
        puntos = 0;
        fin = false;
        marcador.mostrar(0);
        nuevaComida();
        timer.restart();
        tablero.repaint();
    }

    private void nuevaComida() {
        Point p;
        do {
            p = new Point(azar.nextInt(CELDAS), azar.nextInt(CELDAS));
        } while (serpiente.contains(p));
        comida = p;
    }

    private void paso() {
        dx = ndx;
        dy = ndy;
        Point cabeza = serpiente.getFirst();
        Point nueva = new Point(cabeza.x + dx, cabeza.y + dy);

        boolean come = nueva.equals(comida);
        boolean fuera = nueva.x < 0 || nueva.y < 0 || nueva.x >= CELDAS || nueva.y >= CELDAS;
        boolean entraEnCola = !come && nueva.equals(serpiente.getLast());
        if (fuera || (!entraEnCola && serpiente.contains(nueva))) {
            fin = true;
            timer.stop();
            tablero.repaint();
            return;
        }

        serpiente.addFirst(nueva);
        if (come) {
            marcador.mostrar(++puntos);
            if (serpiente.size() == CELDAS * CELDAS) {
                comida = null;
                fin = true;
                timer.stop();
            } else {
                nuevaComida();
            }
        } else {
            serpiente.removeLast();
        }
        tablero.repaint();
    }

    /** Panel donde se dibuja el juego. */
    private class Tablero extends JPanel {
        private static final long serialVersionUID = 1L;

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            g.setColor(new Color(25, 60, 35));
            g.fillRect(0, 0, getWidth(), getHeight());

            if (comida != null) {
                g.setColor(new Color(220, 40, 40));
                g.fillOval(comida.x * TAM + 2, comida.y * TAM + 2, TAM - 4, TAM - 4);
            }
            boolean cabeza = true;
            for (Point p : serpiente) {
                g.setColor(cabeza ? new Color(200, 255, 120) : new Color(110, 220, 90));
                g.fillRoundRect(p.x * TAM + 1, p.y * TAM + 1, TAM - 2, TAM - 2, 8, 8);
                cabeza = false;
            }
            if (fin) {
                g.setColor(Color.WHITE);
                g.setFont(new Font("SansSerif", Font.BOLD, 28));
                String mensaje = comida == null ? "¡Has ganado!" : "GAME OVER";
                int ancho = g.getFontMetrics().stringWidth(mensaje);
                g.drawString(mensaje, (getWidth() - ancho) / 2, getHeight() / 2);
            }
        }
    }
}
