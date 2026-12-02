package juegos;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.LinkedList;
import java.util.Random;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;

/** Snake clásico. Se mueve con las flechas del teclado. */
public class Snake extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final int CELDAS = 20;
    private static final int TAM = 22;

    private final LinkedList<Point> serpiente = new LinkedList<>();
    private final Random azar = new Random();
    private final JLabel lblPuntos = new JLabel("Puntos: 0", SwingConstants.CENTER);
    private final Tablero tablero = new Tablero();
    private final Timer timer;

    private Point comida;
    private int dx, dy;     // dirección actual
    private int ndx, ndy;   // dirección pedida con el teclado
    private int puntos;
    private boolean fin;

    public Snake() {
        setTitle("Snake");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(5, 5));

        lblPuntos.setFont(new Font("SansSerif", Font.BOLD, 18));
        lblPuntos.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        add(lblPuntos, BorderLayout.NORTH);

        tablero.setPreferredSize(new Dimension(CELDAS * TAM, CELDAS * TAM));
        tablero.setFocusable(true);
        tablero.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_UP:    if (dy == 0) { ndx = 0;  ndy = -1; } break;
                    case KeyEvent.VK_DOWN:  if (dy == 0) { ndx = 0;  ndy = 1;  } break;
                    case KeyEvent.VK_LEFT:  if (dx == 0) { ndx = -1; ndy = 0;  } break;
                    case KeyEvent.VK_RIGHT: if (dx == 0) { ndx = 1;  ndy = 0;  } break;
                    default: break;
                }
            }
        });
        add(tablero, BorderLayout.CENTER);

        JPanel sur = new JPanel(new FlowLayout(FlowLayout.CENTER));
        JButton reiniciar = new JButton("Nueva partida");
        reiniciar.setFocusable(false); // para no quitar el foco al tablero
        reiniciar.addActionListener(e -> iniciar());
        sur.add(reiniciar);
        add(sur, BorderLayout.SOUTH);

        timer = new Timer(120, e -> paso());

        // Paramos el temporizador al cerrar la ventana
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                timer.stop();
            }
        });

        pack();
        setLocationRelativeTo(null);
        iniciar();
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
        lblPuntos.setText("Puntos: 0");
        nuevaComida();
        timer.start();
        tablero.requestFocusInWindow();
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

        boolean fuera = nueva.x < 0 || nueva.y < 0 || nueva.x >= CELDAS || nueva.y >= CELDAS;
        if (fuera || serpiente.contains(nueva)) {
            fin = true;
            timer.stop();
            lblPuntos.setText("Fin del juego - Puntos: " + puntos);
            tablero.repaint();
            return;
        }

        serpiente.addFirst(nueva);
        if (nueva.equals(comida)) {
            puntos++;
            lblPuntos.setText("Puntos: " + puntos);
            nuevaComida();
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
                g.drawString("GAME OVER", getWidth() / 2 - 85, getHeight() / 2);
            }
        }
    }
}
