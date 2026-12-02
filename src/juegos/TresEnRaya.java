package juegos;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Tres en raya: tú juegas con X y la máquina con O. */
public class TresEnRaya extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final int[][] LINEAS = {
        {0, 1, 2}, {3, 4, 5}, {6, 7, 8},
        {0, 3, 6}, {1, 4, 7}, {2, 5, 8},
        {0, 4, 8}, {2, 4, 6}
    };

    private final JButton[] casillas = new JButton[9];
    private final JLabel estado = new JLabel("Tu turno (X)", SwingConstants.CENTER);
    private final Random azar = new Random();
    private boolean terminada = false;

    public TresEnRaya() {
        setTitle("Tres en raya");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        estado.setFont(new Font("SansSerif", Font.BOLD, 18));
        estado.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        add(estado, BorderLayout.NORTH);

        JPanel tablero = new JPanel(new GridLayout(3, 3, 5, 5));
        tablero.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        for (int i = 0; i < 9; i++) {
            final int pos = i;
            casillas[i] = new JButton("");
            casillas[i].setFont(new Font("SansSerif", Font.BOLD, 50));
            casillas[i].setFocusPainted(false);
            casillas[i].addActionListener(e -> jugar(pos));
            tablero.add(casillas[i]);
        }
        add(tablero, BorderLayout.CENTER);

        JPanel sur = new JPanel(new FlowLayout(FlowLayout.CENTER));
        JButton reiniciar = new JButton("Nueva partida");
        reiniciar.addActionListener(e -> reiniciar());
        sur.add(reiniciar);
        add(sur, BorderLayout.SOUTH);

        setSize(380, 460);
        setLocationRelativeTo(null);
    }

    private void jugar(int pos) {
        if (terminada || !casillas[pos].getText().isEmpty()) {
            return;
        }
        poner(pos, "X");
        if (comprobarFin("X")) {
            return;
        }
        // Turno de la máquina
        poner(elegirJugadaMaquina(), "O");
        comprobarFin("O");
    }

    private void poner(int pos, String ficha) {
        casillas[pos].setText(ficha);
        casillas[pos].setForeground(ficha.equals("X")
                ? new java.awt.Color(200, 50, 50) : new java.awt.Color(40, 100, 200));
    }

    private int elegirJugadaMaquina() {
        int j = buscarJugada("O");          // ganar
        if (j == -1) j = buscarJugada("X"); // bloquear
        if (j == -1 && casillas[4].getText().isEmpty()) j = 4;
        if (j == -1) {
            List<Integer> libres = new ArrayList<>();
            for (int i = 0; i < 9; i++) {
                if (casillas[i].getText().isEmpty()) libres.add(i);
            }
            j = libres.get(azar.nextInt(libres.size()));
        }
        return j;
    }

    /** Devuelve la casilla libre que completa dos fichas iguales en línea, o -1. */
    private int buscarJugada(String ficha) {
        for (int[] l : LINEAS) {
            int cuenta = 0;
            int vacio = -1;
            for (int p : l) {
                String t = casillas[p].getText();
                if (t.equals(ficha)) cuenta++;
                else if (t.isEmpty()) vacio = p;
            }
            if (cuenta == 2 && vacio >= 0) return vacio;
        }
        return -1;
    }

    /** Comprueba si ha ganado la ficha indicada o si hay empate. */
    private boolean comprobarFin(String ficha) {
        for (int[] l : LINEAS) {
            if (casillas[l[0]].getText().equals(ficha)
                    && casillas[l[1]].getText().equals(ficha)
                    && casillas[l[2]].getText().equals(ficha)) {
                terminada = true;
                estado.setText(ficha.equals("X") ? "¡Has ganado!" : "Gana la máquina");
                return true;
            }
        }
        boolean llena = true;
        for (JButton b : casillas) {
            if (b.getText().isEmpty()) llena = false;
        }
        if (llena) {
            terminada = true;
            estado.setText("Empate");
            return true;
        }
        estado.setText("Tu turno (X)");
        return false;
    }

    private void reiniciar() {
        for (JButton b : casillas) {
            b.setText("");
        }
        terminada = false;
        estado.setText("Tu turno (X)");
    }
}
