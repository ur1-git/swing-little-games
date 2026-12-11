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

    // JPanel se puede serializar. Este identificador pertenece a la clase y sirve para reconocer su versión.
    private static final long serialVersionUID = 1L;
    // Cada juego guarda sus propios puntos. Este panel solo conserva la etiqueta que los enseña.
    private final JLabel valor = new JLabel("0", SwingConstants.CENTER);

    Marcador(String jugador, String etiqueta) {
        // El nombre y la caja de puntos quedan uno al lado del otro, centrados.
        super(new FlowLayout(FlowLayout.CENTER, 18, 5));

        // El juego nos pasa el nombre ya validado. Aquí le añadimos la etiqueta que verá el jugador.
        JLabel nombre = new JLabel("Jugador: " + jugador);
        // deriveFont parte de la fuente del sistema y cambia el peso y el tamaño.
        nombre.setFont(nombre.getFont().deriveFont(Font.BOLD, 16f));
        add(nombre);

        // El número comparte el tamaño y el estilo del nombre para que los dos se lean de un vistazo.
        valor.setFont(valor.getFont().deriveFont(Font.BOLD, 16f));
        // Dentro de la caja ponemos el título arriba y el número en el centro.
        // El borde compuesto combina una línea visible por fuera y un margen vacío por dentro.
        JPanel casilla = new JPanel(new BorderLayout(0, 3));
        // La línea gris enmarca el número y el relleno interior evita que el texto quede pegado a ella.
        casilla.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(112, 124, 149)),
                BorderFactory.createEmptyBorder(3, 10, 4, 10)));
        // Cada juego elige su título. Por ejemplo, Tres en raya pasa «Victorias» y Parejas pasa «Parejas».
        casilla.add(new JLabel(etiqueta, SwingConstants.CENTER), BorderLayout.NORTH);
        casilla.add(valor, BorderLayout.CENTER);
        // Añadimos al panel la caja ya montada. FlowLayout se encarga de dejar el espacio entre ella y el nombre.
        add(casilla);
    }

    // Los juegos llaman a este método cada vez que cambia su puntuación.
    void mostrar(int puntuacion) {
        // JLabel recibe texto, así que convertimos el entero antes de mostrarlo.
        valor.setText(Integer.toString(puntuacion));
    }
}
