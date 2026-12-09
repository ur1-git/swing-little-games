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
    private final JLabel valor = new JLabel("0", SwingConstants.CENTER);

    Marcador(String jugador, String etiqueta) {
        super(new FlowLayout(FlowLayout.CENTER, 18, 5));

        JLabel nombre = new JLabel("Jugador: " + jugador);
        nombre.setFont(nombre.getFont().deriveFont(Font.BOLD, 16f));
        add(nombre);

        valor.setFont(valor.getFont().deriveFont(Font.BOLD, 16f));
        JPanel casilla = new JPanel(new BorderLayout(0, 3));
        casilla.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(112, 124, 149)),
                BorderFactory.createEmptyBorder(3, 10, 4, 10)));
        casilla.add(new JLabel(etiqueta, SwingConstants.CENTER), BorderLayout.NORTH);
        casilla.add(valor, BorderLayout.CENTER);
        add(casilla);
    }

    void mostrar(int puntuacion) {
        valor.setText(Integer.toString(puntuacion));
    }
}
