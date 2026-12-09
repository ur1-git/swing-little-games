package juegos;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/** Dibuja las casillas y traduce el ratón o el teclado a una posición de juego. */
abstract class TableroCuadricula extends JPanel {

    private static final long serialVersionUID = 1L;
    private final int filas;
    private final int columnas;
    private int filaActiva;
    private int columnaActiva;

    TableroCuadricula(int filas, int columnas, int lado) {
        this.filas = filas;
        this.columnas = columnas;
        setPreferredSize(new Dimension(columnas * lado, filas * lado));
        setBackground(new Color(235, 239, 247));
        setFocusable(true);

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent evento) {
                if (!SwingUtilities.isLeftMouseButton(evento) || !contains(evento.getPoint())) {
                    return;
                }
                requestFocusInWindow();
                columnaActiva = ((evento.getX() + 1) * columnas - 1) / getWidth();
                filaActiva = ((evento.getY() + 1) * filas - 1) / getHeight();
                activarCasilla();
            }
        });
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent evento) {
                switch (evento.getKeyCode()) {
                    case KeyEvent.VK_LEFT:  columnaActiva = Math.max(0, columnaActiva - 1); break;
                    case KeyEvent.VK_RIGHT: columnaActiva = Math.min(columnas - 1, columnaActiva + 1); break;
                    case KeyEvent.VK_UP:    filaActiva = Math.max(0, filaActiva - 1); break;
                    case KeyEvent.VK_DOWN:  filaActiva = Math.min(filas - 1, filaActiva + 1); break;
                    case KeyEvent.VK_SPACE:
                    case KeyEvent.VK_ENTER:
                        activarCasilla();
                        break;
                    default:
                        return;
                }
                repaint();
            }
        });
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent evento) {
                repaint();
            }

            @Override
            public void focusLost(FocusEvent evento) {
                repaint();
            }
        });
    }

    private void activarCasilla() {
        pulsar(filaActiva * columnas + columnaActiva);
        repaint();
    }

    protected abstract void pulsar(int posicion);

    protected abstract void pintarCasilla(Graphics2D g, int posicion, int ancho, int alto);

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        for (int fila = 0; fila < filas; fila++) {
            int y = fila * getHeight() / filas;
            int alto = (fila + 1) * getHeight() / filas - y;
            for (int columna = 0; columna < columnas; columna++) {
                int x = columna * getWidth() / columnas;
                int ancho = (columna + 1) * getWidth() / columnas - x;
                Graphics2D casilla = (Graphics2D) g.create(x, y, ancho, alto);
                pintarCasilla(casilla, fila * columnas + columna, ancho, alto);
                if (isFocusOwner() && fila == filaActiva && columna == columnaActiva) {
                    casilla.setColor(new Color(225, 144, 34));
                    casilla.drawRoundRect(6, 6, ancho - 13, alto - 13, 14, 14);
                }
                casilla.dispose();
            }
        }
        g.dispose();
    }
}
