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
    // El tablero mide 20 celdas por lado. Cada celda ocupa 22 píxeles al dibujar.
    private static final int CELDAS = 20;
    private static final int TAM = 22;

    // La lista va de cabeza a cola. En cada paso podemos añadir por delante y quitar por detrás.
    private final LinkedList<Point> serpiente = new LinkedList<>();
    private final Random azar = new Random();
    private final Marcador marcador;
    private final Tablero tablero = new Tablero();
    private final Timer timer;

    private Point comida;
    // Guardamos dos direcciones. Las flechas cambian la pendiente y el reloj la aplica en el próximo paso.
    private int dx, dy;     // dirección actual
    private int ndx, ndy;   // dirección pedida con el teclado
    private int puntos;
    private boolean fin;

    // Esta entrada usa la velocidad normal y un nombre por defecto.
    public Snake() {
        this("Invitado", 120);
    }

    Snake(String jugador, int intervalo) {
        marcador = new Marcador(jugador, "Puntos");
        setTitle("Snake");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(5, 5));

        add(marcador, BorderLayout.NORTH);

        // Las flechas dan un paso sobre un eje. En pantalla, y aumenta hacia abajo.
        tablero.setPreferredSize(new Dimension(CELDAS * TAM, CELDAS * TAM));
        asociarDireccion(KeyEvent.VK_UP, 0, -1);
        asociarDireccion(KeyEvent.VK_DOWN, 0, 1);
        asociarDireccion(KeyEvent.VK_LEFT, -1, 0);
        asociarDireccion(KeyEvent.VK_RIGHT, 1, 0);
        add(tablero, BorderLayout.CENTER);

        // Debajo del tablero mostramos los controles y dejamos a mano el botón de reinicio.
        JPanel sur = new JPanel(new FlowLayout(FlowLayout.CENTER));
        sur.add(new JLabel("Usa las flechas para moverte"));
        JButton reiniciar = new JButton("Nueva partida");
        reiniciar.addActionListener(e -> iniciar());
        sur.add(reiniciar);
        add(sur, BorderLayout.SOUTH);

        // Swing llama a paso cada intervalo de milisegundos. Un intervalo más corto hace el juego más rápido.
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
        // El mapa de teclas detecta la flecha mientras la ventana tiene el foco. El mapa de acciones ejecuta el giro.
        tablero.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(tecla, 0), tecla);
        tablero.getActionMap().put(tecla, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent evento) {
                // Solo aceptamos giros en el eje perpendicular al último paso. Así no puedes darte la vuelta
                // pulsando dos flechas muy rápido entre dos pasos del reloj.
                if ((horizontal != 0 && dx == 0) || (vertical != 0 && dy == 0)) {
                    ndx = horizontal;
                    ndy = vertical;
                }
            }
        });
    }

    private void iniciar() {
        // Volvemos a colocar tres tramos seguidos con la cabeza a la derecha y el contador a cero.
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
        // Empezamos a contar el siguiente paso desde cero, también si el reloj estaba parado.
        timer.restart();
        tablero.repaint();
    }

    private void nuevaComida() {
        // Probamos posiciones al azar hasta encontrar una que no esté ocupada por la serpiente.
        Point p;
        do {
            p = new Point(azar.nextInt(CELDAS), azar.nextInt(CELDAS));
        } while (serpiente.contains(p));
        comida = p;
    }

    private void paso() {
        // Tomamos la dirección pendiente y calculamos dónde caería la cabeza.
        dx = ndx;
        dy = ndy;
        Point cabeza = serpiente.getFirst();
        Point nueva = new Point(cabeza.x + dx, cabeza.y + dy);

        boolean come = nueva.equals(comida);
        boolean fuera = nueva.x < 0 || nueva.y < 0 || nueva.x >= CELDAS || nueva.y >= CELDAS;
        // Entrar en la casilla de la cola está permitido si no comes, porque esa casilla se libera en el mismo paso.
        boolean entraEnCola = !come && nueva.equals(serpiente.getLast());
        // Si la cabeza sale del tablero o choca con el cuerpo, paramos y mostramos el resultado.
        if (fuera || (!entraEnCola && serpiente.contains(nueva))) {
            fin = true;
            timer.stop();
            tablero.repaint();
            return;
        }

        // Ponemos la cabeza nueva. Si come, la cola se queda y la serpiente crece. Si no, quitamos el último tramo.
        serpiente.addFirst(nueva);
        if (come) {
            marcador.mostrar(++puntos);
            // Si ocupa todo el tablero, has ganado y ya no queda ninguna casilla para poner comida.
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

            // Pasamos de celdas a píxeles multiplicando por TAM. Los pequeños márgenes dejan ver el fondo.
            if (comida != null) {
                g.setColor(new Color(220, 40, 40));
                g.fillOval(comida.x * TAM + 2, comida.y * TAM + 2, TAM - 4, TAM - 4);
            }
            // Solo el primer tramo se pinta más claro, para distinguir la cabeza.
            boolean cabeza = true;
            for (Point p : serpiente) {
                g.setColor(cabeza ? new Color(200, 255, 120) : new Color(110, 220, 90));
                g.fillRoundRect(p.x * TAM + 1, p.y * TAM + 1, TAM - 2, TAM - 2, 8, 8);
                cabeza = false;
            }
            if (fin) {
                g.setColor(Color.WHITE);
                g.setFont(new Font("SansSerif", Font.BOLD, 28));
                // Una partida terminada sin comida significa que llenaste el tablero.
                String mensaje = comida == null ? "¡Has ganado!" : "GAME OVER";
                int ancho = g.getFontMetrics().stringWidth(mensaje);
                g.drawString(mensaje, (getWidth() - ancho) / 2, getHeight() / 2);
            }
        }
    }
}
