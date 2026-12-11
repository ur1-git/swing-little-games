package juegos;

// AWT aporta los diseños y las herramientas de dibujo. Swing pone los controles de la ventana.
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.Random;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

/** Adivina el número entre 1 y 100 antes de agotar los intentos. */
public class Adivina extends JFrame {

    // Swing hereda el soporte de serialización. Este número identifica la versión de la clase para Java.
    private static final long serialVersionUID = 1L;
    // El catálogo fija el límite al abrir la ventana. El mismo límite se usa en cada ronda.
    private final int maxIntentos;
    private final Random azar = new Random();
    private final JTextField campo = new JTextField(5);
    private final JButton btnComprobar = new JButton("Comprobar");
    private final JLabel lblPista = new JLabel("Estoy pensando un número del 1 al 100", SwingConstants.CENTER);
    private final JLabel lblIntentos = new JLabel("", SwingConstants.CENTER);
    private final Marcador marcador;
    private final Tablero tablero = new Tablero();

    // Guardamos el secreto, los intentos usados y el intervalo que aún encaja con las pistas.
    // ultimo vale 0 cuando todavía no hay una jugada que dibujar.
    private int secreto;
    private int intentos;
    private int minimo;
    private int maximo;
    private int ultimo;
    private boolean terminado;

    // Este constructor permite abrir el juego con los valores por defecto.
    public Adivina() {
        this("Invitado", 7);
    }

    Adivina(String jugador, int maxIntentos) {
        this.maxIntentos = maxIntentos;
        marcador = new Marcador(jugador, "Puntos");
        setTitle("Adivina el número");
        // Al cerrar esta ventana se libera la partida. El catálogo sigue abierto.
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        // Arriba van el marcador y dos líneas de texto. El tablero ocupa el hueco central.
        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.add(marcador, BorderLayout.NORTH);
        JPanel centro = new JPanel(new GridLayout(2, 1, 5, 5));
        centro.setBorder(BorderFactory.createEmptyBorder(5, 15, 5, 15));
        lblPista.setFont(new Font("SansSerif", Font.BOLD, 16));
        lblIntentos.setFont(new Font("SansSerif", Font.PLAIN, 14));
        centro.add(lblPista);
        centro.add(lblIntentos);
        cabecera.add(centro, BorderLayout.CENTER);
        add(cabecera, BorderLayout.NORTH);
        add(tablero, BorderLayout.CENTER);

        // Abajo colocamos el campo y el botón en una fila, con «Nueva partida» en otra.
        JPanel entrada = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        campo.setFont(new Font("SansSerif", Font.BOLD, 22));
        campo.setHorizontalAlignment(JTextField.CENTER);
        entrada.add(new JLabel("Tu número:"));
        entrada.add(campo);
        entrada.add(btnComprobar);
        JPanel sur = new JPanel(new FlowLayout(FlowLayout.CENTER));
        JButton reiniciar = new JButton("Nueva partida");
        reiniciar.addActionListener(e -> reiniciar());
        sur.add(reiniciar);
        JPanel controles = new JPanel(new BorderLayout());
        controles.add(entrada, BorderLayout.NORTH);
        controles.add(sur, BorderLayout.SOUTH);
        add(controles, BorderLayout.SOUTH);

        // El clic y Enter pasan por la misma comprobación.
        btnComprobar.addActionListener(e -> comprobar());
        campo.addActionListener(e -> comprobar()); // Enter en el campo

        // Preparamos la primera partida antes de ajustar la ventana al tamaño de sus componentes.
        reiniciar();
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(null);
    }

    private void reiniciar() {
        // nextInt(100) da de 0 a 99. Sumamos uno para que el resultado vaya de 1 a 100.
        secreto = azar.nextInt(100) + 1;
        intentos = 0;
        minimo = 1;
        maximo = 100;
        ultimo = 0;
        terminado = false;
        // Dejamos los controles listos por si la ronda anterior acabó con el campo desactivado.
        marcador.mostrar(0);
        campo.setText("");
        campo.setEnabled(true);
        btnComprobar.setEnabled(true);
        lblPista.setText("Estoy pensando un número del 1 al 100");
        lblIntentos.setText("Intentos restantes: " + maxIntentos);
        campo.requestFocusInWindow();
        tablero.repaint();
    }

    private void comprobar() {
        // Si ya salió el resultado, cualquier llamada pendiente se queda aquí.
        if (terminado) {
            return;
        }
        // Primero quitamos espacios y comprobamos el formato y el rango. Los errores de entrada no gastan intentos.
        int n;
        try {
            n = Integer.parseInt(campo.getText().trim());
        } catch (NumberFormatException ex) {
            lblPista.setText("Escribe un número entero");
            return;
        }
        if (n < 1 || n > 100) {
            lblPista.setText("El número debe estar entre 1 y 100");
            return;
        }

        // Aquí ya tenemos una jugada válida. Se guarda para dibujarla y se descuenta un intento.
        ultimo = n;
        intentos++;
        if (n == secreto) {
            lblPista.setText("¡Correcto! Era el " + secreto + " (" + intentos + " intentos)");
            // Sumamos uno porque el intento del acierto también puntúa.
            marcador.mostrar(maxIntentos - intentos + 1);
            terminar();
        } else if (intentos >= maxIntentos) {
            lblPista.setText("Has perdido. Era el " + secreto);
            terminar();
        } else {
            if (n < secreto) {
                // Si te quedaste corto, el secreto empieza como mínimo en n + 1. Conservamos cualquier pista anterior más precisa.
                minimo = Math.max(minimo, n + 1);
                lblPista.setText("Más alto ↑");
            } else {
                // Si te pasaste, el secreto queda por debajo de n. La pista nueva solo puede estrechar el intervalo.
                maximo = Math.min(maximo, n - 1);
                lblPista.setText("Más bajo ↓");
            }
        }
        // Actualizamos el contador, vaciamos el campo y pedimos a Swing que vuelva a dibujar.
        lblIntentos.setText("Intentos restantes: " + (maxIntentos - intentos));
        campo.setText("");
        campo.requestFocusInWindow();
        tablero.repaint();
    }

    // Bloqueamos las jugadas hasta que se pulse «Nueva partida».
    private void terminar() {
        terminado = true;
        campo.setEnabled(false);
        btnComprobar.setEnabled(false);
    }

    private class Tablero extends JPanel {
        private static final long serialVersionUID = 1L;
        // Reservamos espacio a los lados para que quepan los números de los extremos.
        private static final int MARGEN = 36;

        Tablero() {
            setBackground(new Color(235, 239, 247));
            setPreferredSize(new Dimension(460, 110));
        }

        private int coordenada(int numero) {
            // Repartimos las 99 separaciones entre el 1 y el 100 por el ancho disponible.
            return MARGEN + (numero - 1) * (getWidth() - 2 * MARGEN) / 99;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            // Swing limpia el fondo. Dibujamos con una copia del pincel para poder cambiar sus ajustes.
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Dibujamos la escala gris y encima la parte azul. Al terminar, el tramo azul se reduce al secreto.
            int y = getHeight() / 2;
            int inicio = coordenada(terminado ? secreto : minimo);
            int fin = coordenada(terminado ? secreto : maximo);
            g.setColor(new Color(112, 124, 149));
            g.fillRoundRect(coordenada(1) - 5, y - 5, coordenada(100) - coordenada(1) + 10, 10, 10, 10);
            g.setColor(new Color(37, 91, 174));
            g.fillRoundRect(inicio - 5, y - 5, fin - inicio + 10, 10, 10, 10);

            g.setColor(new Color(29, 48, 86));
            g.drawString("1", coordenada(1) - 4, y + 24);
            g.drawString("100", coordenada(100) - 11, y + 24);
            // El punto marca el último intento mientras juegas y el número secreto cuando termina.
            // Restar media anchura del texto lo centra sobre el punto.
            if (ultimo != 0) {
                int x = coordenada(terminado ? secreto : ultimo);
                g.fillOval(x - 6, y - 6, 12, 12);
                String numero = Integer.toString(terminado ? secreto : ultimo);
                g.drawString(numero, x - g.getFontMetrics().stringWidth(numero) / 2, y - 14);
            }
            // Liberamos la copia del pincel que creamos para este dibujo.
            g.dispose();
        }
    }
}
