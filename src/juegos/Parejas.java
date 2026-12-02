package juegos;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;

/** Juego de memoria: encuentra las 8 parejas de símbolos. */
public class Parejas extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final String[] SIMBOLOS = {"★", "♥", "♦", "♣", "♠", "●", "▲", "■"};

    private final JButton[] cartas = new JButton[16];
    private final String[] valores = new String[16];
    private final boolean[] encontrada = new boolean[16];
    private final JLabel lblIntentos = new JLabel("Intentos: 0", SwingConstants.CENTER);

    private int primera = -1;
    private boolean bloqueado = false;
    private int intentos = 0;
    private int aciertos = 0;

    public Parejas() {
        setTitle("Parejas");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        lblIntentos.setFont(new Font("SansSerif", Font.BOLD, 18));
        lblIntentos.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        add(lblIntentos, BorderLayout.NORTH);

        JPanel tablero = new JPanel(new GridLayout(4, 4, 6, 6));
        tablero.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        for (int i = 0; i < 16; i++) {
            final int pos = i;
            cartas[i] = new JButton("?");
            cartas[i].setFont(new Font("SansSerif", Font.BOLD, 36));
            cartas[i].setFocusPainted(false);
            cartas[i].addActionListener(e -> pulsar(pos));
            tablero.add(cartas[i]);
        }
        add(tablero, BorderLayout.CENTER);

        JPanel sur = new JPanel(new FlowLayout(FlowLayout.CENTER));
        JButton reiniciar = new JButton("Nueva partida");
        reiniciar.addActionListener(e -> reiniciar());
        sur.add(reiniciar);
        add(sur, BorderLayout.SOUTH);

        reiniciar();
        setSize(430, 500);
        setLocationRelativeTo(null);
    }

    private void reiniciar() {
        List<String> mezcla = new ArrayList<>();
        for (String s : SIMBOLOS) {
            mezcla.add(s);
            mezcla.add(s);
        }
        Collections.shuffle(mezcla);
        for (int i = 0; i < 16; i++) {
            valores[i] = mezcla.get(i);
            encontrada[i] = false;
            ocultar(i);
        }
        primera = -1;
        bloqueado = false;
        intentos = 0;
        aciertos = 0;
        lblIntentos.setText("Intentos: 0");
    }

    private void mostrar(int i) {
        cartas[i].setText(valores[i]);
    }

    private void ocultar(int i) {
        cartas[i].setText("?");
        cartas[i].setBackground(null);
    }

    private void pulsar(int i) {
        if (bloqueado || encontrada[i] || i == primera) {
            return;
        }
        mostrar(i);
        if (primera == -1) {
            primera = i;
            return;
        }

        intentos++;
        lblIntentos.setText("Intentos: " + intentos);
        final int a = primera;
        final int b = i;
        primera = -1;

        if (valores[a].equals(valores[b])) {
            encontrada[a] = true;
            encontrada[b] = true;
            cartas[a].setBackground(new Color(150, 220, 150));
            cartas[b].setBackground(new Color(150, 220, 150));
            aciertos++;
            if (aciertos == SIMBOLOS.length) {
                JOptionPane.showMessageDialog(this,
                        "¡Enhorabuena! Lo has conseguido en " + intentos + " intentos.");
            }
        } else {
            bloqueado = true;
            Timer t = new Timer(700, e -> {
                ocultar(a);
                ocultar(b);
                bloqueado = false;
            });
            t.setRepeats(false);
            t.start();
        }
    }
}
