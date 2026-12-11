package juegos;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;

/**
 * Devuelve el icono de cada juego.
 * - Si existe el archivo  imagenes/<nombre>.png  lo usa (puedes poner tus propias imágenes).
 * - Si no existe, dibuja una imagen con Graphics2D, así la app funciona sin ficheros externos.
 */
public class Imagenes {

    public static ImageIcon icono(String nombre, int w, int h) {
        // La clave de la tarjeta se usa como nombre del PNG, con una ruta relativa a la carpeta de arranque.
        File f = new File("imagenes/" + nombre + ".png");
        // Si el fichero está ahí, intentamos abrirlo. Si la lectura falla, el dibujo de reserva sigue disponible.
        if (f.exists()) {
            try {
                BufferedImage img = ImageIO.read(f);
                // ImageIO puede devolver null si no reconoce el formato. Una imagen válida se escala al tamaño pedido.
                if (img != null) {
                    // SCALE_SMOOTH intenta suavizar el cambio de tamaño del PNG. w y h son el ancho y alto pedidos por la tarjeta.
                    Image escalada = img.getScaledInstance(w, h, Image.SCALE_SMOOTH);
                    return new ImageIcon(escalada);
                }
            } catch (IOException e) {
                // si falla la lectura, dibujamos la imagen por código
            }
        }
        // Si no salió un icono del fichero, lo dibujamos aquí.
        return new ImageIcon(dibujar(nombre, w, h));
    }

    private static BufferedImage dibujar(String nombre, int w, int h) {
        // Creamos un lienzo en memoria con transparencia. Activamos el suavizado de formas y letras.
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        // Creamos un contexto que pinta sobre la imagen recién creada en memoria.
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Cada clave elige un dibujo. Si no reconocemos la clave, queda un fondo gris.
        switch (nombre) {
            // Cada break sale del switch después de pintar el icono elegido.
            case "banner":
                dibujarBanner(g, w, h);
                break;
            case "tres":
                dibujarTresEnRaya(g, w, h);
                break;
            case "parejas":
                dibujarParejas(g, w, h);
                break;
            case "adivina":
                dibujarAdivina(g, w, h);
                break;
            case "snake":
                dibujarSnake(g, w, h);
                break;
            case "cripta":
                dibujarCripta(g, w, h);
                break;
            default:
                g.setColor(Color.GRAY);
                g.fillRect(0, 0, w, h);
        }
        // Cerramos el pincel y devolvemos la imagen que acabamos de dibujar.
        g.dispose();
        return img;
    }

    private static void dibujarBanner(Graphics2D g, int w, int h) {
        // El degradado cruza el banner en diagonal. Encima van unos círculos semitransparentes y el texto.
        g.setPaint(new GradientPaint(0, 0, new Color(30, 50, 110), w, h, new Color(120, 40, 140)));
        // Las esquinas del banner se recortan con curvas de 30 píxeles.
        g.fillRoundRect(0, 0, w, h, 30, 30);
        g.setColor(new Color(255, 255, 255, 40));
        // Separamos los círculos a lo ancho. El resto de dividir i por tres alterna entre tres alturas.
        for (int i = 0; i < 8; i++) {
            g.fillOval(30 + i * (w / 8), 10 + (i % 3) * 25, 40, 40);
        }
        g.setColor(Color.WHITE);
        // El título crece con la altura del banner y tiene un mínimo de 24. Debajo va el subtítulo en un tamaño menor.
        g.setFont(new Font("SansSerif", Font.BOLD, Math.max(24, h / 2)));
        centrado(g, "SALA DE JUEGOS", w / 2, h / 2 - 6);
        g.setFont(new Font("SansSerif", Font.PLAIN, Math.max(12, h / 7)));
        centrado(g, "Hechos en Java Swing", w / 2, h - h / 6);
    }

    private static void dibujarTresEnRaya(Graphics2D g, int w, int h) {
        fondo(g, w, h, new Color(250, 244, 225));
        // Usamos un trazo redondeado y colocamos las líneas a tercios para formar la cuadrícula.
        g.setStroke(new BasicStroke(w / 28f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(70, 70, 70));
        g.drawLine(w / 3, h / 8, w / 3, h - h / 8);
        g.drawLine(2 * w / 3, h / 8, 2 * w / 3, h - h / 8);
        g.drawLine(w / 8, h / 3, w - w / 8, h / 3);
        g.drawLine(w / 8, 2 * h / 3, w - w / 8, 2 * h / 3);
        // X
        g.setColor(new Color(200, 50, 50));
        // Usamos una fracción del ancho como margen para que la X y la O queden dentro de sus casillas.
        int m = w / 14;
        g.drawLine(m + w / 12, m + h / 12, w / 3 - m, h / 3 - m);
        g.drawLine(w / 3 - m, m + h / 12, m + w / 12, h / 3 - m);
        // O
        g.setColor(new Color(40, 100, 200));
        // El rectángulo de la O empieza en el segundo tercio y se encoge por ambos lados con el margen.
        g.drawOval(w / 3 + m, h / 3 + m, w / 3 - 2 * m, h / 3 - 2 * m);
        // X abajo a la derecha
        g.setColor(new Color(200, 50, 50));
        g.drawLine(2 * w / 3 + m, 2 * h / 3 + m, w - m - w / 12, h - m - h / 12);
        g.drawLine(w - m - w / 12, 2 * h / 3 + m, 2 * w / 3 + m, h - m - h / 12);
    }

    private static void dibujarParejas(Graphics2D g, int w, int h) {
        fondo(g, w, h, new Color(225, 240, 250));
        // Las cartas ocupan dos quintos del ancho y tres quintos del alto. Van centradas a la misma altura.
        int cw = w * 2 / 5;
        int ch = h * 3 / 5;
        int y = (h - ch) / 2;
        g.setColor(new Color(50, 90, 180));
        // La primera carta toma un margen desde la izquierda. En la segunda calculamos el mismo margen desde la derecha.
        g.fillRoundRect(w / 12, y, cw, ch, 20, 20);
        g.setColor(new Color(240, 160, 40));
        g.fillRoundRect(w - w / 12 - cw, y, cw, ch, 20, 20);
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, h / 3));
        // El centro horizontal de cada carta sale de sumar la mitad de su ancho a su borde izquierdo.
        centrado(g, "?", w / 12 + cw / 2, h / 2);
        centrado(g, "★", w - w / 12 - cw / 2, h / 2);
    }

    private static void dibujarAdivina(Graphics2D g, int w, int h) {
        fondo(g, w, h, new Color(255, 248, 210));
        // El círculo toma el lado más corto como referencia para que siempre quepa. Dentro van la pregunta y el rango.
        int d = Math.min(w, h) * 3 / 4;
        g.setColor(new Color(245, 190, 40));
        // Restar el diámetro al ancho y alto deja el espacio sobrante. Repartirlo entre dos centra el círculo.
        g.fillOval((w - d) / 2, (h - d) / 2, d, d);
        g.setColor(new Color(120, 70, 0));
        g.setFont(new Font("SansSerif", Font.BOLD, d / 2));
        centrado(g, "?", w / 2, h / 2 - h / 18);
        g.setFont(new Font("SansSerif", Font.BOLD, h / 10));
        // Ponemos el rango por debajo del centro, con letra más pequeña que el signo de interrogación.
        centrado(g, "1 - 100", w / 2, h / 2 + d / 4);
    }

    private static void dibujarSnake(Graphics2D g, int w, int h) {
        fondo(g, w, h, new Color(25, 60, 35));
        // Definimos una cuadrícula imaginaria y usamos pares de índices para dibujar el cuerpo de la serpiente.
        int c = w / 8;
        g.setColor(new Color(110, 220, 90));
        int[][] cuerpo = {{1, 5}, {2, 5}, {3, 5}, {3, 4}, {3, 3}, {4, 3}, {5, 3}};
        // Cada par de números da una celda del dibujo. Multiplicar por c convierte esa celda a píxeles.
        for (int[] p : cuerpo) {
            g.fillRoundRect(p[0] * c + 2, p[1] * c - c, c - 4, c - 4, 8, 8);
        }
        g.setColor(Color.WHITE);
        g.fillOval(5 * c + c / 4, 2 * c + c / 4, c / 6, c / 6);
        // El punto blanco de arriba es el ojo. Ahora dibujamos la comida en rojo.
        g.setColor(new Color(220, 40, 40));
        // La comida va aparte del cuerpo y se dibuja como un círculo más pequeño que una celda.
        g.fillOval(6 * c + 4, 5 * c, c - 8, c - 8);
    }

    // Este fondo redondeado se comparte entre los iconos de las tarjetas.
    private static void fondo(Graphics2D g, int w, int h, Color c) {
        g.setColor(c);
        g.fillRoundRect(0, 0, w, h, 24, 24);
    }

    private static void dibujarCripta(Graphics2D g, int w, int h) {
        fondo(g, w, h, new Color(34, 26, 39));
        // Dibujamos la cripta con rectángulos sobre una cuadrícula de 16 unidades centrada en el icono.
        int unidad = Math.min(w, h) / 18;
        // x e y dan el origen del dibujo. Todas las piezas suman a ese origen sus desplazamientos en unidades.
        int x = (w - unidad * 16) / 2;
        int y = (h - unidad * 16) / 2;
        g.setColor(new Color(98, 70, 76));
        // Superponemos tres bloques cada vez más estrechos para hacer los escalones del arco.
        g.fillRect(x + unidad * 2, y + unidad * 5, unidad * 12, unidad * 10);
        g.fillRect(x + unidad * 4, y + unidad * 3, unidad * 8, unidad * 3);
        g.fillRect(x + unidad * 6, y + unidad * 2, unidad * 4, unidad * 2);
        // Sobre la silueta de piedra marcamos el hueco oscuro del arco.
        g.setColor(new Color(47, 33, 47));
        g.fillRect(x + unidad * 4, y + unidad * 6, unidad * 8, unidad * 9);
        g.fillRect(x + unidad * 6, y + unidad * 4, unidad * 4, unidad * 2);
        // Las capas claras y oscuras de rectángulos forman la figura dentro del arco.
        g.setColor(new Color(195, 141, 93));
        g.fillRect(x + unidad * 7, y + unidad * 6, unidad * 2, unidad * 7);
        // El rectángulo claro le da un borde iluminado a la pieza central del icono.
        g.setColor(new Color(236, 208, 174));
        g.fillRect(x + unidad * 8, y + unidad * 5, unidad, unidad * 8);
        g.setColor(new Color(156, 99, 69));
        g.fillRect(x + unidad * 5, y + unidad * 12, unidad * 6, unidad);
        g.fillRect(x + unidad * 7, y + unidad * 13, unidad * 2, unidad * 2);
    }

    private static void centrado(Graphics2D g, String s, int cx, int cy) {
        // Java dibuja el texto desde la izquierda y sobre una línea base.
        // Restamos medio ancho y ajustamos por las alturas que suben y bajan de esa línea.
        FontMetrics fm = g.getFontMetrics();
        // cx e cy son el centro que queremos. Ajustamos x e y antes de pasárselos a drawString.
        g.drawString(s, cx - fm.stringWidth(s) / 2, cy + (fm.getAscent() - fm.getDescent()) / 2);
    }
}
