package juegos;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;

/** Juego de memoria: encuentra todas las parejas de símbolos. */
public class Parejas extends JFrame {

    private static final long serialVersionUID = 1L;
    // Hay un símbolo distinto para cada pareja y siempre usamos cuatro columnas.
    private static final String[] SIMBOLOS = {"★", "♥", "♦", "♣", "♠", "●", "▲", "■"};
    private static final int COLUMNAS = 4;

    private final int totalParejas;
    // Los dos arrays usan el mismo índice. Uno guarda el símbolo y el otro si la carta ya se acertó.
    private final String[] valores;
    private final boolean[] encontrada;
    private final JLabel lblIntentos = new JLabel("Intentos: 0", SwingConstants.CENTER);
    private final Marcador marcador;
    private final Tablero tablero;
    private final Timer ocultarPareja;

    // El -1 significa que todavía no hemos levantado esa carta. Los intentos se cuentan de dos en dos cartas.
    private int primera = -1;
    private int segunda = -1;
    private int intentos;
    private int aciertos;

    // Con los ajustes por defecto se usan los ocho símbolos.
    public Parejas() {
        this("Invitado", 8);
    }

    Parejas(String jugador, int totalParejas) {
        this.totalParejas = totalParejas;
        valores = new String[totalParejas * 2];
        encontrada = new boolean[valores.length];
        tablero = new Tablero();
        marcador = new Marcador(jugador, "Parejas");
        // Dejamos ver una pareja equivocada durante 700 ms. El temporizador de Swing se dispara una sola vez.
        ocultarPareja = new Timer(700, e -> ocultarCartas());
        ocultarPareja.setRepeats(false);

        setTitle("Parejas");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                // Al cerrar la ventana cancelamos cualquier vuelta de cartas pendiente.
                ocultarPareja.stop();
            }
        });
        setLayout(new BorderLayout(8, 8));

        // El marcador y los intentos van arriba, las cartas en medio y el botón de reinicio abajo.
        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.add(marcador, BorderLayout.NORTH);
        cabecera.add(lblIntentos, BorderLayout.SOUTH);
        add(cabecera, BorderLayout.NORTH);

        getRootPane().setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        add(tablero, BorderLayout.CENTER);

        JPanel sur = new JPanel(new FlowLayout(FlowLayout.CENTER));
        JButton reiniciar = new JButton("Nueva partida");
        // Devolvemos el foco al tablero para que se pueda seguir con el teclado.
        reiniciar.addActionListener(e -> {
            reiniciar();
            tablero.requestFocusInWindow();
        });
        sur.add(reiniciar);
        add(sur, BorderLayout.SOUTH);

        reiniciar();
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(null);
    }

    private void reiniciar() {
        // La espera de la ronda anterior se cancela antes de repartir las cartas nuevas.
        ocultarPareja.stop();
        // Metemos dos copias de cada símbolo, barajamos y pasamos la lista al array del tablero.
        List<String> mezcla = new ArrayList<>();
        for (int i = 0; i < totalParejas; i++) {
            mezcla.add(SIMBOLOS[i]);
            mezcla.add(SIMBOLOS[i]);
        }
        Collections.shuffle(mezcla);
        mezcla.toArray(valores);
        // Todas las cartas vuelven boca abajo. Borramos las selecciones y los contadores.
        Arrays.fill(encontrada, false);
        primera = -1;
        segunda = -1;
        intentos = 0;
        aciertos = 0;
        marcador.mostrar(0);
        lblIntentos.setText("Intentos: 0");
        tablero.repaint();
    }

    // El temporizador borra la selección temporal. Las parejas acertadas siguen visibles.
    private void ocultarCartas() {
        primera = -1;
        segunda = -1;
        tablero.repaint();
    }

    private void jugar(int i) {
        // Ignoramos el clic si hay dos cartas pendientes de ocultar, si esa carta ya se acertó
        // o si es la misma que acabamos de levantar.
        if (segunda != -1 || encontrada[i] || i == primera) {
            return;
        }
        // La primera carta se queda abierta mientras el jugador elige con qué compararla.
        if (primera == -1) {
            primera = i;
            return;
        }

        // Levantar una segunda carta completa un intento, sea acierto o fallo.
        intentos++;
        lblIntentos.setText("Intentos: " + intentos);
        if (valores[primera].equals(valores[i])) {
            // Marcamos las dos como permanentes y liberamos la selección para la siguiente jugada.
            encontrada[primera] = true;
            encontrada[i] = true;
            primera = -1;
            marcador.mostrar(++aciertos);
            if (aciertos == totalParejas) {
                lblIntentos.setText("¡Tablero completado! Intentos: " + intentos);
            }
        } else {
            // Guardamos la segunda carta para que se vea hasta que salte el temporizador.
            segunda = i;
            ocultarPareja.start();
        }
    }

    private class Tablero extends TableroCuadricula {
        private static final long serialVersionUID = 1L;

        Tablero() {
            // Dividimos el total de cartas entre cuatro para sacar las filas. Cada casilla empieza con 95 píxeles de lado.
            super(valores.length / COLUMNAS, COLUMNAS, 95);
        }

        @Override
        protected void pulsar(int posicion) {
            jugar(posicion);
        }

        @Override
        protected void pintarCasilla(Graphics2D g, int posicion, int ancho, int alto) {
            // Una carta se ve si ya la acertaste o forma parte del intento actual. Las acertadas van en verde.
            boolean visible = encontrada[posicion] || posicion == primera || posicion == segunda;
            if (encontrada[posicion]) {
                g.setColor(new Color(191, 232, 210));
            } else {
                g.setColor(visible ? Color.WHITE : new Color(47, 72, 131));
            }
            g.fillRoundRect(3, 3, ancho - 6, alto - 6, 18, 18);

            String simbolo = visible ? valores[posicion] : "?";
            g.setColor(visible ? new Color(29, 48, 86) : Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, Math.min(ancho, alto) / 2));
            // Medimos el símbolo para centrarlo. drawString usa la línea base, así que ajustamos también la altura.
            FontMetrics medidas = g.getFontMetrics();
            g.drawString(simbolo, (ancho - medidas.stringWidth(simbolo)) / 2,
                    (alto + medidas.getAscent() - medidas.getDescent()) / 2);
        }
    }
}
