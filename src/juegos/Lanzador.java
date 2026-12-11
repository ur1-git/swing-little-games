package juegos;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.HierarchyEvent;
import java.util.function.BiFunction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.JTextField;

/**
 * Ventana principal: una imagen de cabecera y una tarjeta por juego.
 * En cada tarjeta, la IMAGEN es un botón y debajo hay un botón "Jugar".
 *
 * Compilar (desde la carpeta que contiene "juegos"):  javac -encoding UTF-8 juegos/*.java
 * Ejecutar:                                           java juegos.Lanzador
 */
public class Lanzador extends JFrame {

    private static final long serialVersionUID = 1L;
    // Los índices de estos arrays coinciden con el orden del desplegable.
    // En Snake son milisegundos entre pasos. Menos tiempo entre pasos significa más velocidad.
    private static final int[] INTENTOS_ADIVINA = {10, 7, 5};
    private static final int[] INTERVALOS_SNAKE = {170, 120, 85};
    // Recordamos el último nombre válido mientras esté abierta esta ventana.
    private String ultimoNombre = "";

    public Lanzador() {
        setTitle("Sala de juegos");
        // Cerrar el catálogo termina la aplicación completa.
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        // Imagen de cabecera
        JLabel banner = new JLabel(Imagenes.icono("banner", 1080, 110));
        banner.setHorizontalAlignment(SwingConstants.CENTER);
        banner.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));
        add(banner, BorderLayout.NORTH);

        // Tarjetas de los juegos
        // Una sola fila, con tantas columnas como tarjetas añadamos. Los 15 píxeles dan aire entre tarjetas.
        JPanel juegos = new JPanel(new GridLayout(1, 0, 15, 0));
        juegos.setBorder(BorderFactory.createEmptyBorder(0, 15, 0, 15));

        // Cada tarjeta recibe una acción para cuando se pulse. La función interior convierte
        // el nombre y el índice del desplegable en la ventana concreta del juego.
        juegos.add(crearTarjeta("Tres en raya", "tres", () -> configurar(
                "Tres en raya", "Máquina", new String[]{"Fácil", "Normal"}, 1,
                (nombre, nivel) -> new TresEnRaya(nombre, nivel == 0))));
        // Los índices 0, 1 y 2 se convierten en 4, 6 y 8 parejas.
        juegos.add(crearTarjeta("Parejas", "parejas", () -> configurar(
                "Parejas", "Tablero", new String[]{"4 parejas", "6 parejas", "8 parejas"}, 2,
                (nombre, nivel) -> new Parejas(nombre, 4 + nivel * 2))));
        juegos.add(crearTarjeta("Adivina el número", "adivina", () -> configurar(
                "Adivina el número", "Dificultad",
                new String[]{"Fácil (10 intentos)", "Normal (7 intentos)", "Difícil (5 intentos)"}, 1,
                (nombre, nivel) -> new Adivina(nombre, INTENTOS_ADIVINA[nivel]))));
        juegos.add(crearTarjeta("Snake", "snake", () -> configurar(
                "Snake", "Velocidad", new String[]{"Lenta", "Normal", "Rápida"}, 1,
                (nombre, nivel) -> new Snake(nombre, INTERVALOS_SNAKE[nivel]))));
        // La cripta solo pide el nombre. Si se cancela, pedirNombre devuelve null.
        juegos.add(crearTarjeta("Cripta del Ocaso", "cripta", () -> {
            String nombre = pedirNombre("Cripta del Ocaso", null);
            if (nombre != null) new Mazmorra(nombre).setVisible(true);
        }));
        add(juegos, BorderLayout.CENTER);

        // Botón salir
        JPanel sur = new JPanel(new FlowLayout(FlowLayout.CENTER));
        JButton salir = new JButton("Salir");
        salir.addActionListener(e -> System.exit(0));
        sur.add(salir);
        add(sur, BorderLayout.SOUTH);

        // Fijamos el tamaño inicial y centramos la ventana en la pantalla.
        setSize(1140, 470);
        setLocationRelativeTo(null);
    }

    // Todas las tarjetas tienen la misma estructura, con el título arriba y dos formas de abrir el juego.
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

        // Tanto la imagen como «Jugar» llaman a la misma acción.
        JButton jugar = new JButton("Jugar");
        jugar.addActionListener(e -> abrirJuego.run());
        tarjeta.add(jugar, BorderLayout.SOUTH);

        return tarjeta;
    }

    private void configurar(String titulo, String ajuste, String[] opciones, int seleccion,
                             BiFunction<String, Integer, JFrame> crearJuego) {
        // Cargamos las opciones de este juego y dejamos marcada la que indica seleccion.
        JComboBox<String> lista = new JComboBox<>(opciones);
        lista.setSelectedIndex(seleccion);
        JLabel etiquetaAjuste = new JLabel(ajuste);
        etiquetaAjuste.setLabelFor(lista);
        JPanel ajustes = new JPanel(new GridLayout(1, 2, 8, 0));
        ajustes.add(etiquetaAjuste);
        ajustes.add(lista);
        // Si se confirma el nombre, usamos apply para llamar al constructor que nos pasó la tarjeta.
        String jugador = pedirNombre(titulo, ajustes);
        if (jugador != null) crearJuego.apply(jugador, lista.getSelectedIndex()).setVisible(true);
    }

    private String pedirNombre(String titulo, JPanel ajustes) {
        // El 24 define el ancho orientativo del campo. El límite real se comprueba al aceptar.
        JTextField nombre = new JTextField(ultimoNombre, 24);
        JLabel etiquetaNombre = new JLabel("Nombre");
        etiquetaNombre.setLabelFor(nombre);

        JPanel filaNombre = new JPanel(new GridLayout(1, 2, 8, 0));
        filaNombre.add(etiquetaNombre);
        filaNombre.add(nombre);
        // Una fila para el nombre y otra para el ajuste si ese juego lo tiene.
        JPanel configuracion = new JPanel(new GridLayout(0, 1, 0, 8));
        configuracion.add(filaNombre);
        if (ajustes != null) configuracion.add(ajustes);
        // Cuando el diálogo se hace visible, pedimos el foco en el siguiente turno de Swing.
        nombre.addHierarchyListener(evento -> {
            if ((evento.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && nombre.isShowing()) {
                SwingUtilities.invokeLater(nombre::requestFocusInWindow);
            }
        });

        // El diálogo se repite si el nombre falla la comprobación. Cancelar o cerrar sale con null.
        String[] botones = {"Jugar", "Cancelar"};
        while (JOptionPane.showOptionDialog(this, configuracion, titulo, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE, null, botones, botones[0]) == JOptionPane.OK_OPTION) {
            // trim quita los espacios de los extremos. Guardamos el nombre solo si pasa la comprobación.
            String jugador = nombre.getText().trim();
            if (!jugador.isEmpty() && jugador.length() <= 24) {
                ultimoNombre = jugador;
                return jugador;
            }
            JOptionPane.showMessageDialog(this, "Introduce un nombre de entre 1 y 24 caracteres.",
                    titulo, JOptionPane.WARNING_MESSAGE);
        }
        return null;
    }

    public static void main(String[] args) {
        // Creamos y mostramos la interfaz en el hilo que Swing usa para atender sus eventos.
        SwingUtilities.invokeLater(() -> new Lanzador().setVisible(true));
    }
}
