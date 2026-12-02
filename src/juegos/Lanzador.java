package juegos;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/**
 * Ventana principal: una imagen de cabecera y una tarjeta por juego.
 * En cada tarjeta, la IMAGEN es un botón y debajo hay un botón "Jugar".
 *
 * Compilar (desde la carpeta que contiene "juegos"):  javac -encoding UTF-8 juegos/*.java
 * Ejecutar:                                           java juegos.Lanzador
 */
public class Lanzador extends JFrame {

    private static final long serialVersionUID = 1L;

    public Lanzador() {
        setTitle("Sala de juegos");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        // Imagen de cabecera
        JLabel banner = new JLabel(Imagenes.icono("banner", 900, 110));
        banner.setHorizontalAlignment(SwingConstants.CENTER);
        banner.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));
        add(banner, BorderLayout.NORTH);

        // Tarjetas de los juegos
        JPanel juegos = new JPanel(new GridLayout(1, 4, 15, 0));
        juegos.setBorder(BorderFactory.createEmptyBorder(0, 15, 0, 15));

        juegos.add(crearTarjeta("Tres en raya", "tres", () -> new TresEnRaya().setVisible(true)));
        juegos.add(crearTarjeta("Parejas", "parejas", () -> new Parejas().setVisible(true)));
        juegos.add(crearTarjeta("Adivina el número", "adivina", () -> new Adivina().setVisible(true)));
        juegos.add(crearTarjeta("Snake", "snake", () -> new Snake().setVisible(true)));
        add(juegos, BorderLayout.CENTER);

        // Botón salir
        JPanel sur = new JPanel(new FlowLayout(FlowLayout.CENTER));
        JButton salir = new JButton("Salir");
        salir.addActionListener(e -> System.exit(0));
        sur.add(salir);
        add(sur, BorderLayout.SOUTH);

        setSize(960, 470);
        setLocationRelativeTo(null);
    }

    private JPanel crearTarjeta(String titulo, String clave, Runnable abrirJuego) {
        JPanel tarjeta = new JPanel(new BorderLayout(5, 5));
        tarjeta.setBorder(BorderFactory.createLineBorder(java.awt.Color.LIGHT_GRAY));

        JLabel etiqueta = new JLabel(titulo, SwingConstants.CENTER);
        etiqueta.setFont(new Font("SansSerif", Font.BOLD, 16));
        tarjeta.add(etiqueta, BorderLayout.NORTH);

        // La imagen ES el botón
        JButton botonImagen = new JButton(Imagenes.icono(clave, 180, 180));
        botonImagen.setFocusPainted(false);
        botonImagen.setToolTipText("Abrir " + titulo);
        botonImagen.setPreferredSize(new Dimension(200, 200));
        botonImagen.addActionListener(e -> abrirJuego.run());
        tarjeta.add(botonImagen, BorderLayout.CENTER);

        JButton jugar = new JButton("Jugar");
        jugar.addActionListener(e -> abrirJuego.run());
        tarjeta.add(jugar, BorderLayout.SOUTH);

        return tarjeta;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Lanzador().setVisible(true));
    }
}
