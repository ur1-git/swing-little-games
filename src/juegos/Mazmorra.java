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
    // Estas medidas tienen que coincidir con las de pixel.js para que Java lea bien los fotogramas.
    private static final int ANCHO = 384;
    private static final int ALTO = 224;
    // Estos dos colores son para el marco y sus textos. El mundo interior ya viene coloreado desde Node.
    private static final Color FONDO = new Color(24, 19, 28);
    private static final Color TEXTO = new Color(218, 185, 157);
    // El panel es donde pintamos y donde escuchamos los botones y el movimiento del ratón.
    private final Pantalla pantalla = new Pantalla();
    // Swing hace de ventana y Node ejecuta el juego. ordenes es la tubería por la que le mandamos los controles.
    private transient Process motor;
    private transient BufferedWriter ordenes;
    // Robot nos deja devolver el puntero al centro. ultimoX sirve para medir cuánto se movió desde el evento anterior.
    private transient Robot raton;
    private boolean capturado;
    private int ultimoX;
    // El hilo lector y el de Swing comparten estos dos campos. volatile hace visibles sus cambios entre hilos.
    private volatile boolean cerrada;
    // Guardamos una referencia por imagen. El lector publica una nueva cuando ya rellenó todos sus píxeles.
    private transient volatile BufferedImage fotograma;

    Mazmorra(String jugador) {
        setTitle("Cripta del Ocaso");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        // Construimos un marco oscuro con el jugador arriba, la imagen en medio y los controles abajo.
        JPanel marco = new JPanel(new BorderLayout());
        marco.setBackground(FONDO);
        // Dejamos diez píxeles a izquierda y derecha como marco lateral.
        marco.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        // A partir de aquí, add coloca las piezas dentro de este panel oscuro.
        setContentPane(marco);

        JLabel nombre = etiqueta("CRIPTA DEL OCASO   /   JUGADOR  " + jugador, 13);
        // La cabecera deja un poco de aire alrededor del nombre para que se distinga de la zona de juego.
        nombre.setBorder(BorderFactory.createEmptyBorder(10, 5, 10, 5));
        add(nombre, BorderLayout.NORTH);
        add(pantalla, BorderLayout.CENTER);
        JLabel controles = etiqueta("WASD mover   ·   Ratón / ← → mirar   ·   Izq. atacar   ·   Der. bloquear   ·   Esc pausa", 12);
        controles.setBorder(BorderFactory.createEmptyBorder(9, 0, 9, 0));
        add(controles, BorderLayout.SOUTH);

        // Mandamos un mensaje al pulsar y otro al soltar para que Node sepa qué teclas siguen apretadas.
        for (String tecla : new String[]{"W", "A", "S", "D", "LEFT", "RIGHT"}) {
            // Swing usa nombres como LEFT en las teclas. El protocolo de Node espera left y otras órdenes en minúsculas.
            String codigo = tecla.toLowerCase(Locale.ROOT);
            asociar("pressed " + tecla, () -> enviar("down " + codigo));
            asociar("released " + tecla, () -> enviar("up " + codigo));
        }
        // Enter y Esc se controlan en Java porque también cambian el estado del cursor.
        asociar(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), this::activar);
        asociar(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), this::pausar);

        // El primer clic izquierdo entra en la partida. Luego el izquierdo ataca y el derecho mantiene la guardia.
        MouseAdapter entrada = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent evento) {
                if (SwingUtilities.isLeftMouseButton(evento)) {
                    // Si la partida tiene el puntero, el clic izquierdo se envía al motor como ataque.
                    if (capturado) enviar("attack");
                    else activar();
                } else if (capturado && SwingUtilities.isRightMouseButton(evento)) {
                    enviar("block");
                }
            }

            @Override
            public void mouseReleased(MouseEvent evento) {
                // Levantar el botón derecho baja la guardia solo si todavía estamos capturando el ratón.
                if (capturado && SwingUtilities.isRightMouseButton(evento)) enviar("release");
            }

            @Override
            // Tanto mover como arrastrar el ratón pueden girar la cámara, incluso con un botón pulsado.
            public void mouseMoved(MouseEvent evento) {
                mirar(evento);
            }

            @Override
            public void mouseDragged(MouseEvent evento) {
                mirar(evento);
            }
        };
        // El mismo adaptador se registra dos veces porque Swing separa los clics del movimiento.
        pantalla.addMouseListener(entrada);
        pantalla.addMouseMotionListener(entrada);
        addWindowFocusListener(new WindowAdapter() {
            @Override
            // Si cambias de ventana, pausamos y devolvemos el puntero al escritorio.
            public void windowLostFocus(WindowEvent evento) {
                pausar();
            }
        });

        pack();
        // Con un tamaño mínimo dejamos sitio para mostrar la ayuda y seguir viendo la partida.
        setMinimumSize(new Dimension(690, 440));
        setLocationRelativeTo(null);
        iniciarMotor();
    }

    // La cabecera y la ayuda comparten el color y el tipo de letra. Cada una elige su tamaño.
    private JLabel etiqueta(String texto, int tamano) {
        JLabel etiqueta = new JLabel(texto, SwingConstants.CENTER);
        etiqueta.setForeground(TEXTO);
        etiqueta.setFont(new Font(Font.MONOSPACED, Font.PLAIN, tamano));
        return etiqueta;
    }

    private void asociar(String tecla, Runnable accion) {
        // Esta versión pasa de nombres como «pressed W» al objeto que entiende el mapa de teclas.
        asociar(KeyStroke.getKeyStroke(tecla), accion);
    }

    private void asociar(KeyStroke tecla, Runnable accion) {
        // Asociamos una tecla con una acción mientras esta ventana tenga el foco, aunque otro componente esté seleccionado.
        pantalla.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(tecla, tecla);
        // Ponemos el mismo KeyStroke como clave de ambos mapas. La acción llama al Runnable que elegimos.
        pantalla.getActionMap().put(tecla, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent evento) {
                accion.run();
            }
        });
    }

    private void iniciarMotor() {
        // Las rutas salen de la carpeta de arranque. Primero miramos si viene Node en runtime y, si falta, se busca en el PATH.
        Path programa = Paths.get("mazmorra", "juego.js").toAbsolutePath();
        boolean windows = System.getProperty("os.name").toLowerCase(Locale.ROOT).startsWith("windows");
        // El archivo portátil lleva .exe en Windows. En los demás casos se usa el nombre node.
        String ejecutable = windows ? "node.exe" : "node";
        Path incluido = Paths.get("runtime", ejecutable).toAbsolutePath();
        try {
            // Comprobamos la ruta del JS antes de iniciar el proceso. Así podemos mostrar un aviso concreto si se abrió desde otra carpeta.
            if (!Files.isRegularFile(programa)) {
                pantalla.error = "Abre el catálogo desde la raíz de JuegosSwing.";
                return;
            }
            // Con una ruta absoluta se ejecuta la copia incluida. Con solo el nombre, el sistema busca el ejecutable.
            String comando = Files.isRegularFile(incluido) ? incluido.toString() : ejecutable;
            // stdout lleva los píxeles y stdin recibe los controles. Dejamos stderr aparte para ver los errores.
            motor = new ProcessBuilder(comando, programa.toString())
                    .redirectError(ProcessBuilder.Redirect.INHERIT).start();
            // Las órdenes que espera Node son texto ASCII, una por línea.
            ordenes = new BufferedWriter(new OutputStreamWriter(motor.getOutputStream(), StandardCharsets.US_ASCII));
        } catch (IOException ex) {
            pantalla.error = "No se pudo iniciar Node.js. Usa el paquete portátil o revisa el PATH.";
            return;
        }

        // Leer un fotograma puede quedarse esperando datos. Usamos otro hilo para que Swing siga respondiendo.
        // Al ser daemon, ese hilo no mantiene viva la aplicación por su cuenta.
        Thread lector = new Thread(this::leerFotogramas, "Fotogramas de Cripta del Ocaso");
        lector.setDaemon(true);
        lector.start();
    }

    private void leerFotogramas() {
        // Este bloque cierra la tubería al salir por final de lectura o por error.
        try (DataInputStream flujo = new DataInputStream(motor.getInputStream())) {
            while (!cerrada) {
                // Creamos una imagen de tres bytes por píxel en orden azul, verde y rojo.
                // readFully espera los bytes de un fotograma completo antes de publicarlo para Swing.
                BufferedImage imagen = new BufferedImage(ANCHO, ALTO, BufferedImage.TYPE_3BYTE_BGR);
                flujo.readFully(((DataBufferByte) imagen.getRaster().getDataBuffer()).getData());
                // Publicamos la imagen completa y pedimos un repintado. Swing puede juntar varias peticiones si recibe muchos fotogramas.
                fotograma = imagen;
                pantalla.repaint();
            }
        } catch (IOException ex) {
            // Si se corta la lectura, cambiamos el cursor y el aviso en el hilo de Swing.
            SwingUtilities.invokeLater(() -> {
                // Al cerrar la ventana a propósito también se corta la tubería. Esa salida no necesita un mensaje de error.
                if (!cerrada) {
                    soltarRaton();
                    pantalla.error = "La mazmorra se ha cerrado. Vuelve a abrirla desde el catálogo.";
                    pantalla.repaint();
                }
            });
        }
    }

    private void enviar(String orden) {
        // Solo intentamos escribir si el proceso llegó a arrancar y sigue vivo.
        if (ordenes == null || cerrada || !motor.isAlive()) return;
        try {
            ordenes.write(orden);
            // El salto de línea marca dónde acaba esta orden para el lector de Node.
            ordenes.newLine();
            // Vaciamos el búfer para que Node reciba la orden en cuanto pulsamos.
            ordenes.flush();
        } catch (IOException ignored) {
            // El lector mostrará el aviso al cerrarse el proceso.
        }
    }

    private void activar() {
        // Necesitamos el motor en marcha y el panel visible para mandar Enter y ubicar el cursor.
        if (motor == null || !motor.isAlive() || !pantalla.isShowing()) return;
        // Enter inicia, reanuda o prepara otra partida. Solo capturamos el cursor una vez.
        enviar("enter");
        if (capturado) return;
        capturado = true;
        // Tomamos la mitad del panel como punto de referencia inicial del puntero.
        ultimoX = pantalla.getWidth() / 2;
        try {
            // Creamos el Robot para el dispositivo en el que está la ventana, algo útil si hay varias pantallas.
            raton = new Robot(pantalla.getGraphicsConfiguration().getDevice());
            centrarRaton();
            // La imagen vacía sirve de cursor invisible mientras estás jugando.
            BufferedImage transparente = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            pantalla.setCursor(Toolkit.getDefaultToolkit().createCustomCursor(transparente, new Point(), "Juego"));
        } catch (AWTException | SecurityException ex) {
            raton = null;
            // Las flechas permiten girar aunque el escritorio limite la captura.
        }
    }

    private void mirar(MouseEvent evento) {
        // Si no se pudo crear el Robot, dejamos de leer movimiento relativo. Girar con las flechas sigue disponible.
        if (!capturado || raton == null) return;
        int x = evento.getX();
        int centro = pantalla.getWidth() / 2;
        // Enviamos cuánto se movió el ratón en horizontal. Si se alejó del centro, lo recolocamos
        // para que pueda seguir girando sin quedarse en un borde de la pantalla.
        if (x != ultimoX) enviar("look " + (x - ultimoX));
        // Medimos la distancia horizontal y vertical al centro. Basta pasarse en un eje para recolocar el puntero.
        if (Math.abs(x - centro) > pantalla.getWidth() / 4
                || Math.abs(evento.getY() - pantalla.getHeight() / 2) > pantalla.getHeight() / 4) {
            centrarRaton();
        } else {
            // Cuando el puntero sigue dentro de la zona, la próxima orden se medirá desde este x.
            ultimoX = x;
        }
    }

    private void centrarRaton() {
        // Robot usa coordenadas de todo el escritorio. Sumamos el centro del panel a su posición en pantalla.
        Point origen = pantalla.getLocationOnScreen();
        ultimoX = pantalla.getWidth() / 2;
        raton.mouseMove(origen.x + ultimoX, origen.y + pantalla.getHeight() / 2);
    }

    // Node deja de simular la partida y Swing suelta el ratón.
    private void pausar() {
        enviar("pause");
        soltarRaton();
    }

    private void soltarRaton() {
        // Borramos el estado de captura y restauramos el cursor del sistema.
        capturado = false;
        raton = null;
        pantalla.setCursor(Cursor.getDefaultCursor());
    }

    @Override
    public void dispose() {
        // Avisamos al lector de que la ventana se cierra y terminamos el proceso que producía imágenes.
        cerrada = true;
        if (motor != null) motor.destroy();
        super.dispose();
    }

    private class Pantalla extends JPanel {
        private static final long serialVersionUID = 1L;
        private String error;

        Pantalla() {
            setBackground(new Color(11, 9, 14));
            // El tamaño inicial del panel pide el doble de la resolución del fotograma.
            setPreferredSize(new Dimension(ANCHO * 2, ALTO * 2));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            // Nos quedamos con una referencia local al último fotograma completo mientras lo pintamos.
            BufferedImage imagen = fotograma;
            // Si aún no tenemos imagen, enseñamos el mensaje de carga o el error en su sitio.
            if (error != null || imagen == null) {
                graphics.setColor(TEXTO);
                String mensaje = error == null ? "Abriendo la cripta…" : error;
                int ancho = graphics.getFontMetrics().stringWidth(mensaje);
                // Centramos el texto de carga o error midiendo su anchura con la fuente actual.
                graphics.drawString(mensaje, (getWidth() - ancho) / 2, getHeight() / 2);
                return;
            }
            // Elegimos la escala que cabe en ambos ejes, de modo que mantenemos las proporciones.
            // El vecino más cercano conserva los píxeles definidos al agrandar la imagen.
            double escala = Math.min((double) getWidth() / ANCHO, (double) getHeight() / ALTO);
            // Multiplicamos los dos lados por la misma escala y dejamos el espacio sobrante repartido a ambos lados.
            int ancho = (int) (ANCHO * escala), alto = (int) (ALTO * escala);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(imagen, (getWidth() - ancho) / 2, (getHeight() - alto) / 2, ancho, alto, null);
            // Cerramos la copia de Graphics2D donde cambiamos la interpolación.
            g.dispose();
        }
    }
}
