package juegos;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.Random;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

/** Adivina el número entre 1 y 100 en un máximo de 7 intentos. */
public class Adivina extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final int MAX_INTENTOS = 7;

    private final Random azar = new Random();
    private final JTextField campo = new JTextField(5);
    private final JButton btnComprobar = new JButton("Comprobar");
    private final JLabel lblPista = new JLabel("Estoy pensando un número del 1 al 100", SwingConstants.CENTER);
    private final JLabel lblIntentos = new JLabel("", SwingConstants.CENTER);

    private int secreto;
    private int intentos;
    private boolean terminado;

    public Adivina() {
        setTitle("Adivina el número");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        JPanel centro = new JPanel(new GridLayout(2, 1, 5, 5));
        centro.setBorder(BorderFactory.createEmptyBorder(20, 15, 5, 15));
        lblPista.setFont(new Font("SansSerif", Font.BOLD, 16));
        lblIntentos.setFont(new Font("SansSerif", Font.PLAIN, 14));
        centro.add(lblPista);
        centro.add(lblIntentos);
        add(centro, BorderLayout.NORTH);

        JPanel entrada = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        campo.setFont(new Font("SansSerif", Font.BOLD, 22));
        campo.setHorizontalAlignment(JTextField.CENTER);
        entrada.add(new JLabel("Tu número:"));
        entrada.add(campo);
        entrada.add(btnComprobar);
        add(entrada, BorderLayout.CENTER);

        JPanel sur = new JPanel(new FlowLayout(FlowLayout.CENTER));
        JButton reiniciar = new JButton("Nueva partida");
        reiniciar.addActionListener(e -> reiniciar());
        sur.add(reiniciar);
        add(sur, BorderLayout.SOUTH);

        btnComprobar.addActionListener(e -> comprobar());
        campo.addActionListener(e -> comprobar()); // Enter en el campo

        reiniciar();
        setSize(480, 250);
        setLocationRelativeTo(null);
    }

    private void reiniciar() {
        secreto = azar.nextInt(100) + 1;
        intentos = 0;
        terminado = false;
        campo.setText("");
        campo.setEnabled(true);
        btnComprobar.setEnabled(true);
        lblPista.setText("Estoy pensando un número del 1 al 100");
        lblIntentos.setText("Intentos restantes: " + MAX_INTENTOS);
        campo.requestFocusInWindow();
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

        intentos++;
        if (n == secreto) {
            lblPista.setText("¡Correcto! Era el " + secreto + " (" + intentos + " intentos)");
            terminar();
        } else if (intentos >= MAX_INTENTOS) {
            lblPista.setText("Has perdido. Era el " + secreto);
            terminar();
        } else {
            lblPista.setText(n < secreto ? "Más alto ↑" : "Más bajo ↓");
        }
        lblIntentos.setText("Intentos restantes: " + (MAX_INTENTOS - intentos));
        campo.setText("");
        campo.requestFocusInWindow();
    }

    private void terminar() {
        terminado = true;
        campo.setEnabled(false);
        btnComprobar.setEnabled(false);
    }
}
