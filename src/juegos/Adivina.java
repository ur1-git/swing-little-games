package juegos;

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

    private static final long serialVersionUID = 1L;
    private final int maxIntentos;
    private final Random azar = new Random();
    private final JTextField campo = new JTextField(5);
    private final JButton btnComprobar = new JButton("Comprobar");
    private final JLabel lblPista = new JLabel("Estoy pensando un número del 1 al 100", SwingConstants.CENTER);
    private final JLabel lblIntentos = new JLabel("", SwingConstants.CENTER);
    private final Marcador marcador;
    private final Tablero tablero = new Tablero();

    private int secreto;
    private int intentos;
    private int minimo;
    private int maximo;
    private int ultimo;
    private boolean terminado;

    public Adivina() {
        this("Invitado", 7);
    }

    Adivina(String jugador, int maxIntentos) {
        this.maxIntentos = maxIntentos;
        marcador = new Marcador(jugador, "Puntos");
        setTitle("Adivina el número");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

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

        btnComprobar.addActionListener(e -> comprobar());
        campo.addActionListener(e -> comprobar()); // Enter en el campo

        reiniciar();
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(null);
    }

    private void reiniciar() {
        secreto = azar.nextInt(100) + 1;
        intentos = 0;
        minimo = 1;
        maximo = 100;
        ultimo = 0;
        terminado = false;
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
        if (terminado) {
            return;
        }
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

        ultimo = n;
        intentos++;
        if (n == secreto) {
            lblPista.setText("¡Correcto! Era el " + secreto + " (" + intentos + " intentos)");
            marcador.mostrar(maxIntentos - intentos + 1);
            terminar();
        } else if (intentos >= maxIntentos) {
            lblPista.setText("Has perdido. Era el " + secreto);
            terminar();
        } else {
            if (n < secreto) {
                minimo = Math.max(minimo, n + 1);
                lblPista.setText("Más alto ↑");
            } else {
                maximo = Math.min(maximo, n - 1);
                lblPista.setText("Más bajo ↓");
            }
        }
        lblIntentos.setText("Intentos restantes: " + (maxIntentos - intentos));
        campo.setText("");
        campo.requestFocusInWindow();
        tablero.repaint();
    }

    private void terminar() {
        terminado = true;
        campo.setEnabled(false);
        btnComprobar.setEnabled(false);
    }

    private class Tablero extends JPanel {
        private static final long serialVersionUID = 1L;
        private static final int MARGEN = 36;

        Tablero() {
            setBackground(new Color(235, 239, 247));
            setPreferredSize(new Dimension(460, 110));
        }

        private int coordenada(int numero) {
            return MARGEN + (numero - 1) * (getWidth() - 2 * MARGEN) / 99;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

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
            if (ultimo != 0) {
                int x = coordenada(terminado ? secreto : ultimo);
                g.fillOval(x - 6, y - 6, 12, 12);
                String numero = Integer.toString(terminado ? secreto : ultimo);
                g.drawString(numero, x - g.getFontMetrics().stringWidth(numero) / 2, y - 14);
            }
            g.dispose();
        }
    }
}
