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
    // Los dos juegos comparten la cuadrícula. La fila y la columna activas indican dónde está el cursor del teclado.
    private final int filas;
    private final int columnas;
    private int filaActiva;
    private int columnaActiva;

    TableroCuadricula(int filas, int columnas, int lado) {
        this.filas = filas;
        this.columnas = columnas;
        // lado sirve para calcular el tamaño inicial. Al dibujar usamos las medidas reales del panel.
        setPreferredSize(new Dimension(columnas * lado, filas * lado));
        setBackground(new Color(235, 239, 247));
        // Así el tablero puede recibir las flechas y marcar la casilla seleccionada.
        setFocusable(true);

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent evento) {
                // Solo nos interesa el botón izquierdo y un punto dentro del tablero.
                if (!SwingUtilities.isLeftMouseButton(evento) || !contains(evento.getPoint())) {
                    return;
                }
                requestFocusInWindow();
                // Convertimos los píxeles en índices. El +1 y el -1 hacen coincidir el clic con
                // los bordes que salen al redondear hacia abajo las divisiones del dibujo.
                columnaActiva = ((evento.getX() + 1) * columnas - 1) / getWidth();
                filaActiva = ((evento.getY() + 1) * filas - 1) / getHeight();
                activarCasilla();
            }
        });
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent evento) {
                // Las flechas mueven la selección sin salirse del tablero. Espacio y Enter juegan en esa casilla.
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
        // Repintamos al recibir o perder el foco para mostrar u ocultar el borde naranja.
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
        // Convertimos fila y columna en un índice corrido. En 3 columnas, fila 1 y columna 2 dan 5.
        pulsar(filaActiva * columnas + columnaActiva);
        repaint();
    }

    // Cada juego decide qué ocurre al pulsar y qué aspecto tiene la casilla.
    // La cuadrícula se encarga de localizarla y darle un hueco donde dibujar.
    protected abstract void pulsar(int posicion);

    protected abstract void pintarCasilla(Graphics2D g, int posicion, int ancho, int alto);

    @Override
    protected void paintComponent(Graphics graphics) {
        // Limpiamos el fondo y activamos el suavizado de los bordes.
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        for (int fila = 0; fila < filas; fila++) {
            // Calculamos cada tamaño restando dos bordes consecutivos. Así no sobran píxeles cuando
            // el ancho o el alto del panel no se divide justo entre el número de casillas.
            int y = fila * getHeight() / filas;
            int alto = (fila + 1) * getHeight() / filas - y;
            for (int columna = 0; columna < columnas; columna++) {
                int x = columna * getWidth() / columnas;
                int ancho = (columna + 1) * getWidth() / columnas - x;
                // Esta copia del pincel tiene su origen en la esquina de la casilla y queda recortada a ella.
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
