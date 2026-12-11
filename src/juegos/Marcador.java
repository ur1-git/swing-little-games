package juegos;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Cabecera común de las partidas. */
final class Marcador extends JPanel {

    private static final long serialVersionUID = 1L;
    // Cada juego guarda sus propios puntos. Este panel solo conserva la etiqueta que los enseña.
    private final JLabel valor = new JLabel("0", SwingConstants.CENTER);

    Marcador(String jugador, String etiqueta) {
        // El nombre y la caja de puntos quedan uno al lado del otro, centrados.
        super(new FlowLayout(FlowLayout.CENTER, 18, 5));

        JLabel nombre = new JLabel("Jugador: " + jugador);
        nombre.setFont(nombre.getFont().deriveFont(Font.BOLD, 16f));
        add(nombre);

        valor.setFont(valor.getFont().deriveFont(Font.BOLD, 16f));
        // Dentro de la caja ponemos el título arriba y el número en el centro.
        // El borde compuesto combina una línea visible por fuera y un margen vacío por dentro.
        JPanel casilla = new JPanel(new BorderLayout(0, 3));
        casilla.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(112, 124, 149)),
                BorderFactory.createEmptyBorder(3, 10, 4, 10)));
        casilla.add(new JLabel(etiqueta, SwingConstants.CENTER), BorderLayout.NORTH);
        casilla.add(valor, BorderLayout.CENTER);
        add(casilla);
    }

    // Los juegos llaman a este método cada vez que cambia su puntuación.
    void mostrar(int puntuacion) {
        valor.setText(Integer.toString(puntuacion));
    }
}
