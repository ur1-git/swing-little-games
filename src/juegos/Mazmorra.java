package juegos;

import java.awt.AWTException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.io.BufferedWriter;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/** Ventana Swing que muestra los fotogramas del juego JavaScript. */
final class Mazmorra extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final int ANCHO = 384;
    private static final int ALTO = 224;
    private static final Color FONDO = new Color(24, 19, 28);
    private static final Color TEXTO = new Color(218, 185, 157);
    private final Pantalla pantalla = new Pantalla();
    private transient Process motor;
    private transient BufferedWriter ordenes;
    private transient Robot raton;
    private boolean capturado;
    private int ultimoX;
    private volatile boolean cerrada;
    private transient volatile BufferedImage fotograma;

    Mazmorra(String jugador) {
        setTitle("Cripta del Ocaso");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        JPanel marco = new JPanel(new BorderLayout());
        marco.setBackground(FONDO);
        marco.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        setContentPane(marco);

        JLabel nombre = etiqueta("CRIPTA DEL OCASO   /   JUGADOR  " + jugador, 13);
        nombre.setBorder(BorderFactory.createEmptyBorder(10, 5, 10, 5));
        add(nombre, BorderLayout.NORTH);
        add(pantalla, BorderLayout.CENTER);
        JLabel controles = etiqueta("WASD mover   ·   Ratón / ← → mirar   ·   Izq. atacar   ·   Der. bloquear   ·   Esc pausa", 12);
        controles.setBorder(BorderFactory.createEmptyBorder(9, 0, 9, 0));
        add(controles, BorderLayout.SOUTH);

        for (String tecla : new String[]{"W", "A", "S", "D", "LEFT", "RIGHT"}) {
            String codigo = tecla.toLowerCase(Locale.ROOT);
            asociar("pressed " + tecla, () -> enviar("down " + codigo));
            asociar("released " + tecla, () -> enviar("up " + codigo));
        }
        asociar(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), this::activar);
        asociar(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), this::pausar);

        MouseAdapter entrada = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent evento) {
                if (SwingUtilities.isLeftMouseButton(evento)) {
                    if (capturado) enviar("attack");
                    else activar();
                } else if (capturado && SwingUtilities.isRightMouseButton(evento)) {
                    enviar("block");
                }
            }

            @Override
            public void mouseReleased(MouseEvent evento) {
                if (capturado && SwingUtilities.isRightMouseButton(evento)) enviar("release");
            }

            @Override
            public void mouseMoved(MouseEvent evento) {
                mirar(evento);
            }

            @Override
            public void mouseDragged(MouseEvent evento) {
                mirar(evento);
            }
        };
        pantalla.addMouseListener(entrada);
        pantalla.addMouseMotionListener(entrada);
        addWindowFocusListener(new WindowAdapter() {
            @Override
            public void windowLostFocus(WindowEvent evento) {
                pausar();
            }
        });

        pack();
        setMinimumSize(new Dimension(690, 440));
        setLocationRelativeTo(null);
        iniciarMotor();
    }

    private JLabel etiqueta(String texto, int tamano) {
        JLabel etiqueta = new JLabel(texto, SwingConstants.CENTER);
        etiqueta.setForeground(TEXTO);
        etiqueta.setFont(new Font(Font.MONOSPACED, Font.PLAIN, tamano));
        return etiqueta;
    }

    private void asociar(String tecla, Runnable accion) {
        asociar(KeyStroke.getKeyStroke(tecla), accion);
    }

    private void asociar(KeyStroke tecla, Runnable accion) {
        pantalla.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(tecla, tecla);
        pantalla.getActionMap().put(tecla, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent evento) {
                accion.run();
            }
        });
    }

    private void iniciarMotor() {
        Path programa = Paths.get("mazmorra", "juego.js").toAbsolutePath();
        boolean windows = System.getProperty("os.name").toLowerCase(Locale.ROOT).startsWith("windows");
        String ejecutable = windows ? "node.exe" : "node";
        Path incluido = Paths.get("runtime", ejecutable).toAbsolutePath();
        try {
            if (!Files.isRegularFile(programa)) {
                pantalla.error = "Abre el catálogo desde la raíz de JuegosSwing.";
                return;
            }
            String comando = Files.isRegularFile(incluido) ? incluido.toString() : ejecutable;
            motor = new ProcessBuilder(comando, programa.toString())
                    .redirectError(ProcessBuilder.Redirect.INHERIT).start();
            ordenes = new BufferedWriter(new OutputStreamWriter(motor.getOutputStream(), StandardCharsets.US_ASCII));
        } catch (IOException ex) {
            pantalla.error = "No se pudo iniciar Node.js. Usa el paquete portátil o revisa el PATH.";
            return;
        }

        Thread lector = new Thread(this::leerFotogramas, "Fotogramas de Cripta del Ocaso");
        lector.setDaemon(true);
        lector.start();
    }

    private void leerFotogramas() {
        try (DataInputStream flujo = new DataInputStream(motor.getInputStream())) {
            while (!cerrada) {
                BufferedImage imagen = new BufferedImage(ANCHO, ALTO, BufferedImage.TYPE_3BYTE_BGR);
                flujo.readFully(((DataBufferByte) imagen.getRaster().getDataBuffer()).getData());
                fotograma = imagen;
                pantalla.repaint();
            }
        } catch (IOException ex) {
            SwingUtilities.invokeLater(() -> {
                if (!cerrada) {
                    soltarRaton();
                    pantalla.error = "La mazmorra se ha cerrado. Vuelve a abrirla desde el catálogo.";
                    pantalla.repaint();
                }
            });
        }
    }

    private void enviar(String orden) {
        if (ordenes == null || cerrada || !motor.isAlive()) return;
        try {
            ordenes.write(orden);
            ordenes.newLine();
            ordenes.flush();
        } catch (IOException ignored) {
            // El lector mostrará el aviso al cerrarse el proceso.
        }
    }

    private void activar() {
        if (motor == null || !motor.isAlive() || !pantalla.isShowing()) return;
        enviar("enter");
        if (capturado) return;
        capturado = true;
        ultimoX = pantalla.getWidth() / 2;
        try {
            raton = new Robot(pantalla.getGraphicsConfiguration().getDevice());
            centrarRaton();
            BufferedImage transparente = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            pantalla.setCursor(Toolkit.getDefaultToolkit().createCustomCursor(transparente, new Point(), "Juego"));
        } catch (AWTException | SecurityException ex) {
            raton = null;
            // Las flechas permiten girar aunque el escritorio limite la captura.
        }
    }

    private void mirar(MouseEvent evento) {
        if (!capturado || raton == null) return;
        int x = evento.getX();
        int centro = pantalla.getWidth() / 2;
        if (x != ultimoX) enviar("look " + (x - ultimoX));
        if (Math.abs(x - centro) > pantalla.getWidth() / 4
                || Math.abs(evento.getY() - pantalla.getHeight() / 2) > pantalla.getHeight() / 4) {
            centrarRaton();
        } else {
            ultimoX = x;
        }
    }

    private void centrarRaton() {
        Point origen = pantalla.getLocationOnScreen();
        ultimoX = pantalla.getWidth() / 2;
        raton.mouseMove(origen.x + ultimoX, origen.y + pantalla.getHeight() / 2);
    }

    private void pausar() {
        enviar("pause");
        soltarRaton();
    }

    private void soltarRaton() {
        capturado = false;
        raton = null;
        pantalla.setCursor(Cursor.getDefaultCursor());
    }

    @Override
    public void dispose() {
        cerrada = true;
        if (motor != null) motor.destroy();
        super.dispose();
    }

    private class Pantalla extends JPanel {
        private static final long serialVersionUID = 1L;
        private String error;

        Pantalla() {
            setBackground(new Color(11, 9, 14));
            setPreferredSize(new Dimension(ANCHO * 2, ALTO * 2));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            BufferedImage imagen = fotograma;
            if (error != null || imagen == null) {
                graphics.setColor(TEXTO);
                String mensaje = error == null ? "Abriendo la cripta…" : error;
                int ancho = graphics.getFontMetrics().stringWidth(mensaje);
                graphics.drawString(mensaje, (getWidth() - ancho) / 2, getHeight() / 2);
                return;
            }
            double escala = Math.min((double) getWidth() / ANCHO, (double) getHeight() / ALTO);
            int ancho = (int) (ANCHO * escala), alto = (int) (ALTO * escala);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(imagen, (getWidth() - ancho) / 2, (getHeight() - alto) / 2, ancho, alto, null);
            g.dispose();
        }
    }
}
