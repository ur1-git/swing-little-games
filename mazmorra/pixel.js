"use strict";

// Generamos una imagen pequeña para que se vean los píxeles al ampliarla. VISTA acaba donde empieza el marcador.
const ANCHO = 384;
// De los 224 píxeles de alto, los primeros 184 son vista y los 40 restantes sirven para los indicadores.
const ALTO = 224;
const VISTA = 184;
// Las texturas son de 32 por 32 píxeles. PLANO fija cuánto se abre la cámara hacia los lados.
const TEXTURA = 32;
// Con 0,66, en el extremo de la pantalla miramos hacia delante y unos 0,66 hacia un lado.
const PLANO = 0.66;
// Guardamos la pantalla en un único array por filas. profundidad guarda la distancia a la pared en cada columna.
const pantalla = { ancho: ANCHO, alto: ALTO, pixeles: new Uint32Array(ANCHO * ALTO) };
// Solo hay una distancia por columna porque las paredes se proyectan como tiras verticales.
const profundidad = new Float32Array(ANCHO);
// Empaquetamos rojo, verde y azul como 0xRRGGBB. Los desplazamientos de bits ponen cada canal en su sitio.
const color = (r, g, b) => (r << 16) | (g << 8) | b;
// parseInt con base 16 lee cadenas como «ff0000», que representa rojo puro.
const rgb = (tono) => parseInt(tono, 16);

function ruido(x, y, semilla) {
    // Mezclamos las coordenadas y la semilla con cuentas de 32 bits.
    // Los ocho bits altos dan un valor de 0 a 255, que llevamos a la escala de 0 a 1.
    let n = Math.imul(x + semilla * 137, 374761393) + Math.imul(y, 668265263);
    // Mezclar el número con una copia desplazada ayuda a que dos coordenadas vecinas produzcan valores distintos.
    n = Math.imul(n ^ (n >>> 13), 1274126177);
    // El desplazamiento sin signo de 24 bits deja solo el byte superior para hacer la división.
    return ((n ^ (n >>> 16)) >>> 24) / 255;
}

function luz(c, brillo, calidez = 0) {
    // Sacamos los tres canales, ajustamos el brillo y añadimos más rojo que azul para que la luz parezca cálida.
    // La operación `| 0` quita los decimales y Math.min evita pasar de 255.
    return color(
        // Desplazamos 16 bits para leer el rojo y 8 para leer el verde. & 255 aísla un byte.
        Math.min(255, (((c >> 16) & 255) * brillo + calidez) | 0),
        Math.min(255, (((c >> 8) & 255) * brillo + calidez * 0.47) | 0),
        // El azul ya está en el byte inferior. Recibe menos calidez que el verde y el rojo.
        Math.min(255, ((c & 255) * brillo + calidez * 0.13) | 0)
    );
}

function superficie(ancho, alto) {
    // Los dibujos pequeños tienen el mismo formato que la pantalla. Las zonas sin pintar se quedan a cero.
    return { ancho, alto, pixeles: new Uint32Array(ancho * alto) };
}

function rect(destino, x, y, w, h, tinta) {
    // Recortamos el rectángulo a la superficie. fill pinta de un tirón el tramo de cada fila, con el final excluido.
    const limite = Math.min(destino.ancho, Math.ceil(x + w));
    // Redondeamos los bordes para cubrir filas enteras. Los límites impiden pintar fuera del lienzo.
    for (let fila = Math.max(0, Math.floor(y)); fila < Math.min(destino.alto, Math.ceil(y + h)); fila++) {
        // Multiplicar fila por el ancho da el comienzo de esa fila en el array. Luego sumamos la columna.
        const inicio = Math.max(0, Math.floor(x));
        if (inicio < limite) destino.pixeles.fill(tinta, fila * destino.ancho + inicio, fila * destino.ancho + limite);
    }
}

function poligono(destino, puntos, tinta) {
    // Para rellenar un polígono, recorremos solo las filas entre su punto más alto y el más bajo.
    // map extrae las coordenadas Y. Los tres puntos las pasan a Math.min como argumentos separados.
    const arriba = Math.max(0, Math.floor(Math.min(...puntos.map(p => p[1]))));
    const abajo = Math.min(destino.alto, Math.ceil(Math.max(...puntos.map(p => p[1]))));
    for (let y = arriba; y < abajo; y++) {
        // Buscamos dónde cruza la fila cada arista. j empieza en el último vértice para cerrar el contorno.
        const cortes = [];
        for (let i = 0, j = puntos.length - 1; i < puntos.length; j = i++) {
            // i y j son los índices de los dos extremos. La actualización del for convierte el extremo actual en anterior.
            const [x1, y1] = puntos[j], [x2, y2] = puntos[i];
            // Si un extremo queda por encima y el otro al otro lado, interpolamos la X del corte.
            // Comparar ambos booleanos evita contar las aristas horizontales y permite tratar los vértices sin duplicar el cruce.
            if ((y1 > y) !== (y2 > y)) cortes.push(x1 + (y - y1) * (x2 - x1) / (y2 - y1));
        }
        // De izquierda a derecha, cada par de cruces delimita un tramo interior que podemos rellenar.
        cortes.sort((a, b) => a - b);
        for (let i = 0; i + 1 < cortes.length; i += 2) {
            // ceil empieza en el primer píxel a la derecha del corte izquierdo. El corte derecho queda fuera del tramo.
            const inicio = Math.max(0, Math.ceil(cortes[i]));
            const fin = Math.min(destino.ancho, Math.ceil(cortes[i + 1]));
            // Si después de recortar queda un tramo vacío, no hay nada que pintar.
            if (inicio < fin) destino.pixeles.fill(tinta, y * destino.ancho + inicio, y * destino.ancho + fin);
        }
    }
}

function textura(base, tipo) {
    // Creamos una textura una vez. Luego el renderizador puede repetirla en toda la superficie.
    const tabla = new Uint32Array(TEXTURA * TEXTURA);
    for (let y = 0; y < TEXTURA; y++) {
        for (let x = 0; x < TEXTURA; x++) {
            // y >> 3 equivale a dividir entre ocho y redondear hacia abajo. Alternamos la junta para escalonar los ladrillos.
            const fila = y >> 3;
            // Alternar la suma de ocho píxeles corre media piedra el inicio de la junta en cada fila impar.
            const junta = (x + (fila % 2) * 8) % 16;
            // Partimos de un poco de ruido y cambiamos el brillo para dar relieve a juntas, bordes y grietas.
            let intensidad = 0.77 + ruido(x, y, tipo + 6) * 0.34;
            // El 4 dibuja el suelo, el 5 y el 6 hacen placas con borde. Los demás son variantes de pared.
            if (tipo === 4) {
                // Los múltiplos de ocho marcan las juntas horizontales. La fila de al lado se aclara para simular relieve.
                if (y % 8 === 0 || junta === 0) intensidad *= 0.49;
                if (y % 8 === 1 || junta === 1) intensidad *= 1.21;
            } else if (tipo === 5 || tipo === 6) {
                // De las cuatro distancias al borde elegimos la más pequeña. La última columna y fila son la 31.
                const borde = Math.min(x, y, 31 - x, 31 - y);
                if (borde < 2) intensidad *= borde === 0 ? 0.32 : 0.55;
                if (borde === 2) intensidad *= 1.2;
                if ((x + y * 2) % 27 === 0) intensidad *= 0.64;
            } else {
                if (y % 8 === 0 || junta === 0) intensidad *= 0.41;
                if (y % 8 === 1 || junta === 1) intensidad *= 1.32;
                // Tomar el resto de esta suma crea marcas inclinadas. La condición de y oscurece la franja inferior.
                if ((x + 2 * y + (y >> 2)) % 31 === 0) intensidad *= 0.60;
                if (y > 24) intensidad *= 0.85;
                // Los tipos 2 y 3 añaden tiras claras verticales u horizontales, respectivamente.
                if (tipo === 2 && (x === 3 || x === 28)) intensidad *= 1.31;
                if (tipo === 3 && (y === 3 || y === 28)) intensidad *= 1.25;
            }
            // Guardamos el color ya sombreado en un array plano que luego se puede consultar por coordenadas.
            tabla[y * TEXTURA + x] = luz(rgb(base), intensidad);
        }
    }
    return tabla;
}

// Dejamos el índice 0 vacío para que cada valor del mapa apunte al material correspondiente.
const muros = [null, textura("64606c", 1), textura("65526c", 2), textura("6d535d", 3)];
const suelo = textura("51434d", 4);
const techo = textura("3c3444", 5);

function puerta(abierta) {
    // El fondo del sello también usa la textura cuadrada. Después repintamos el hueco del arco.
    const tabla = textura(abierta ? "4d6260" : "413343", 6);
    for (let y = 2; y < 31; y++) {
        for (let x = 2; x < 30; x++) {
            // La zona del arco combina una parte recta y una redonda. Por dentro dibujamos la reja y la insignia del sello.
            const arco = y >= 9 || (x - 15.5) ** 2 + (y - 10) ** 2 < 116;
            // Los límites de x mantienen un marco de piedra a izquierda y derecha.
            if (arco && x > 4 && x < 27) {
                // El resto de dividir x por cinco repite los barrotes. Los dos valores de y añaden los travesaños.
                const reja = x % 5 <= 1 || y === 16 || y === 24;
                // Sumar las distancias horizontal y vertical produce un rombo alrededor del centro indicado.
                const insignia = Math.abs(x - 15) + Math.abs(y - 18) < 5;
                // El sello cambia de paleta al abrirse. El brillo irregular da profundidad al hueco.
                tabla[y * TEXTURA + x] = abierta
                    ? luz(rgb(insignia ? "ceedb7" : "578971"), 0.66 + ruido(x, y, 12) * 0.55)
                    : rgb(insignia ? "b9634d" : reja ? "736170" : "25202d");
            }
        }
    }
    return tabla;
}

// La posición 0 es el sello cerrado y la 1 el abierto. Así podemos elegir con un booleano convertido a número.
const puertas = [puerta(false), puerta(true)];

function guardia(tipo, carga, herido) {
    // Dibujamos un guardián por capas sobre un lienzo transparente. Cada lista describe los vértices de una pieza.
    const s = superficie(38, 51);
    // Esta función corta evita tener que repetir el lienzo y la conversión del color en cada pieza.
    const p = (forma, tinta) => poligono(s, forma, rgb(tinta));
    const capa = tipo ? "542835" : "3d3049";
    // Estar herido tiñe el metal de rojo. En reposo cada tipo usa su propio tono.
    const metal = herido ? "c46a5a" : tipo ? "796064" : "726573";
    // Empezamos por la silueta más oscura y le superponemos una capa algo más estrecha para dejar borde.
    p([[12,15],[24,14],[30,22],[34,47],[25,49],[19,45],[8,49],[4,46],[9,26]], "201826");
    p([[13,17],[24,17],[28,23],[30,46],[24,47],[19,43],[10,46],[7,44]], capa);
    // Sobre la capa van las piernas, la armadura y los brillos del torso.
    p([[11,36],[16,34],[17,46],[15,49],[9,49]], "392e3c");
    p([[21,33],[27,37],[28,49],[22,49],[19,46]], "3e3442");
    p([[10,19],[16,16],[22,16],[28,21],[25,34],[20,38],[15,36],[12,31]], "29252f");
    p([[12,20],[18,18],[25,21],[23,31],[19,34],[15,31]], metal);
    p([[13,21],[18,19],[18,29],[15,31]], "98838a");
    p([[19,22],[23,21],[22,29],[19,33]], "433847");
    p([[11,32],[25,32],[25,35],[11,35]], "2f242a");
    // Este pequeño rectángulo hace de hebilla sobre el cinturón oscuro.
    rect(s,17,32,4,3,rgb("a37c55"));
    // Añadimos las hombreras y el casco. Dos puntos luminosos hacen de ojos.
    p([[10,15],[8,23],[9,29],[13,26],[15,20]], metal);
    p([[24,17],[30,20],[31,24],[26,27],[24,23]], metal);
    p([[12,8],[15,5],[19,3],[24,6],[26,10],[24,17],[20,20],[14,17]], "201b25");
    p([[14,8],[19,5],[24,8],[25,11],[22,16],[16,16],[13,12]], metal);
    p([[14,9],[18,7],[20,8],[18,10],[14,11]], "9f8c87");
    p([[15,11],[24,11],[22,15],[17,15]], "241a26");
    // Los ojos se aclaran cuando empieza la carga. Los dos rectángulos tienen un solo píxel de alto.
    rect(s,16,12,2,1,rgb(carga ? "fff6c1" : "e1755e"));
    rect(s,21,12,2,1,rgb(carga ? "fff6c1" : "e1755e"));
    // Cuando prepara el golpe, levantamos la espada y dibujamos el brazo en otra postura.
    if (carga) {
        p([[26,25],[27,20],[31,17],[33,11],[36,12],[35,18],[29,27]], metal);
        p([[30,14],[34,14],[34,1],[32,0],[31,4]], "d3c5a2");
        rect(s,28,12,8,2,rgb("a87763"));
        rect(s,32,2,1,9,rgb("f1e4c3"));
    } else {
        // En la postura normal, el brazo y la hoja bajan por el lado derecho de la silueta.
        p([[27,22],[30,22],[34,32],[30,35],[27,30]], metal);
        p([[29,31],[32,30],[36,44],[34,46],[31,42]], "b2a1a0");
        rect(s,27,31,7,2,rgb("ab8060"));
    }
    return s;
}

// Precalculamos un dibujo normal, uno preparando el golpe y otro herido para cada tipo de guardián.
const guardias = [0, 1].map(tipo => [guardia(tipo, false, false), guardia(tipo, true, false), guardia(tipo, false, true)]);

function llama(variante) {
    // Primero va el soporte de la antorcha. Las capas de fuego se aclaran hacia el centro.
    const s = superficie(15, 32);
    poligono(s, [[4,15],[11,15],[10,22],[8,30],[6,30],[5,21]], rgb("55392e"));
    rect(s,4,16,7,3,rgb("8b5a3d"));
    // variante cambia la altura de algunas puntas del fuego entre un dibujo y el siguiente.
    poligono(s, [[4,16],[2,11],[4,6],[6,9],[9,1+variante],[11,5],[11,8],[13,10],[11,16]], rgb("b96336"));
    poligono(s, [[5,15],[4,11],[7,8],[7,11],[10,5+variante],[11,11],[10,15]], rgb("f2a85a"));
    poligono(s, [[6,15],[6,12],[9,9+variante],[10,14],[9,16]], rgb("ffe1a3"));
    // Este píxel suelto es una chispa que se mueve con la variante de llama.
    rect(s, 6 + variante, 1 + variante, 1, 1, rgb("f5bd70"));
    return s;
}

// Cambiar entre estas tres siluetas hace que la llama parezca moverse.
const llamas = [llama(0), llama(1), llama(2)];

function botella() {
    // La botella se forma con un contorno, el corcho, el líquido y un par de brillos.
    const s = superficie(15, 19);
    const p = (forma, tinta) => poligono(s, forma, rgb(tinta));
    p([[5,2],[10,2],[10,7],[13,11],[14,15],[11,18],[4,18],[1,15],[2,11],[5,7]], "2c1e31");
    // El corcho queda en la parte alta del contorno y el cuello ocupa unos píxeles debajo.
    rect(s,5,1,5,3,rgb("d6a86e"));
    rect(s,6,4,3,4,rgb("bd8ca7"));
    p([[5,8],[10,8],[13,12],[12,16],[10,17],[5,17],[3,15],[3,11]], "9b3b62");
    p([[5,9],[9,9],[11,11],[10,15],[6,15],[4,13]], "d9607a");
    // Los dos reflejos claros ayudan a que la botella parezca de cristal.
    rect(s,5,11,2,3,rgb("ffd5bf"));
    rect(s,6,15,4,1,rgb("ed9b94"));
    return s;
}

const pocion = botella();

// Guardamos cuatro muestras de luz por casilla en cada eje. La rejilla entera cubre 32 por 32 casillas.
const MUESTRAS = 4;
const AREA_LUZ = 128;
// Guardamos la referencia a la lista para detectar si cambió desde el último fotograma.
let antorchasPrevias;
let nivelesLuz;
function prepararLuz(antorchas) {
    // Si la lista de antorchas es la misma, reutilizamos la luz calculada.
    if (antorchas === antorchasPrevias) return;
    antorchasPrevias = antorchas;
    // Reservamos un decimal por muestra de luz y usamos el ancho de la rejilla para encontrar cada fila.
    nivelesLuz = new Float32Array(AREA_LUZ * AREA_LUZ);
    for (let y = 0; y < AREA_LUZ; y++) {
        for (let x = 0; x < AREA_LUZ; x++) {
            // En cada punto buscamos la distancia al cuadrado a la antorcha más cercana, con un tope de 16.
            // La fórmula da más luz de cerca y baja suavemente con la distancia.
            let cerca = 16;
            for (const antorcha of antorchas) {
                // Dividimos por MUESTRAS para comparar en las mismas unidades del mapa que usan las antorchas.
                cerca = Math.min(cerca, (x / MUESTRAS - antorcha.x) ** 2 + (y / MUESTRAS - antorcha.y) ** 2);
            }
            nivelesLuz[y * AREA_LUZ + x] = 1 / (1 + cerca * 0.53);
        }
    }
}

function fuego(x, y) {
    // Pasamos de coordenadas del mapa a índices de la rejilla y usamos la muestra entera.
    const cx = x * MUESTRAS, cy = y * MUESTRAS;
    // Accedemos a la muestra más cercana hacia abajo en cada eje. Si falta esa entrada, usamos luz 0.
    return nivelesLuz[(cy | 0) * AREA_LUZ + (cx | 0)] || 0;
}

function planos(j, horizonte, dx, dy, px, py, temblor) {
    for (let y = 0; y < VISTA; y++) {
        // Bajo el horizonte dibujamos suelo y encima techo. Cerca del horizonte vemos puntos más lejanos.
        const piso = y > horizonte;
        // El 0,5 del denominador evita dividir por cero justo en la fila del horizonte.
        const distancia = VISTA * 0.50 / Math.max(0.5, Math.abs(y - horizonte));
        const material = piso ? suelo : techo;
        // El suelo y el techo parten de brillos ligeramente distintos. Ambos pierden luz a distancia.
        const base = (piso ? 0.54 : 0.53) / (1 + distancia * 0.24);
        // Calculamos cuánto avanzar por el mapa por cada píxel de pantalla, empezando en el extremo izquierdo.
        const sx = distancia * 2 * px / ANCHO, sy = distancia * 2 * py / ANCHO;
        // Desde el jugador avanzamos en la dirección frontal menos la lateral, que es el borde izquierdo de la vista.
        let xMundo = j.x + distancia * (dx - px);
        let yMundo = j.y + distancia * (dy - py);
        // Cada píxel se pinta con el punto del mundo actual y luego avanzamos un paso lateral.
        for (let x = 0; x < ANCHO; x++, xMundo += sx, yMundo += sy) {
            // & 31 conserva los cinco bits bajos y hace que la textura de 32 se repita al cruzar una casilla.
            const tx = Math.floor(xMundo * TEXTURA) & 31;
            const ty = Math.floor(yMundo * TEXTURA) & 31;
            // Solo miramos la luz de antorchas dentro del mapa. La distancia y la luz cambian cada píxel del plano.
            const candela = xMundo >= 0 && yMundo >= 0 && xMundo < 29 && yMundo < 22
                ? fuego(xMundo, yMundo) * temblor : 0;
            // Buscamos el píxel de textura que toca. La antorcha suma brillo y además cambia la calidez.
            pantalla.pixeles[y * ANCHO + x] = luz(material[ty * TEXTURA + tx],
                base + candela * 0.40, candela * 25 + 2);
        }
    }
}

function paredes(partida, horizonte, dx, dy, px, py, temblor) {
    const j = partida.jugador;
    for (let x = 0; x < ANCHO; x++) {
        // Lanzamos un rayo por columna. Sumamos una parte del vector lateral a la dirección de la mirada.
        const rayoX = dx + px * (2 * x / ANCHO - 1);
        // El factor de la columna va de -1 en el borde izquierdo a casi 1 en el derecho.
        const rayoY = dy + py * (2 * x / ANCHO - 1);
        // Empezamos en la casilla del jugador. paso indica hacia qué vecino vamos y salto cuánto tarda
        // el rayo entre dos bordes del mismo eje.
        let mx = j.x | 0, my = j.y | 0;
        // Cada salto mide la distancia entre dos bordes del mapa en ese eje. Si la componente del rayo es 0,
        // la distancia sale infinita porque en ese eje nunca cruza al siguiente borde.
        const saltoX = Math.abs(1 / rayoX), saltoY = Math.abs(1 / rayoY);
        // El signo elige si los siguientes índices de columna y fila aumentan o disminuyen.
        const pasoX = rayoX < 0 ? -1 : 1, pasoY = rayoY < 0 ? -1 : 1;
        // Estas son las distancias hasta el primer borde vertical y horizontal desde el punto de partida real.
        let tx = (pasoX < 0 ? j.x - mx : mx + 1 - j.x) * saltoX;
        let ty = (pasoY < 0 ? j.y - my : my + 1 - j.y) * saltoY;
        let lado, tipo;
        // Saltamos al borde más cercano y avanzamos una casilla en ese eje. Paramos en la primera pared del rayo.
        do {
            // tx y ty miden cuánto queda hasta el siguiente cruce de cada eje desde el origen del rayo.
            // Si coinciden, este código visita primero el siguiente borde Y.
            lado = tx < ty;
            if (lado) { tx += saltoX; mx += pasoX; }
            else { ty += saltoY; my += pasoY; }
            // 0 deja pasar el rayo. Cualquier otro valor indica un muro y sirve luego para elegir la textura.
            tipo = partida.mapa[my][mx];
        } while (!tipo);

        // Deshacemos el último incremento para obtener la distancia al impacto. La guardamos para tapar objetos detrás de la pared.
        const distancia = lado ? tx - saltoX : ty - saltoY;
        // Esta distancia está medida hacia delante, en la misma escala que z al proyectar los objetos.
        profundidad[x] = distancia;
        // Una pared cercana ocupa más alto en pantalla. El horizonte divide esa altura en dos.
        const alto = VISTA / distancia;
        const cima = horizonte - alto / 2;
        // La parte decimal de la coordenada del impacto nos da la columna de la textura.
        // Según la cara que vemos, invertimos esa columna para orientar el dibujo.
        const impactoX = j.x + distancia * rayoX, impactoY = j.y + distancia * rayoY;
        const coordenada = lado ? impactoY : impactoX;
        // Si el impacto cae a un cuarto de casilla, por ejemplo, la columna de la textura es la 8 antes de invertirla.
        let u = (coordenada - Math.floor(coordenada)) * TEXTURA | 0;
        // Restar a 31 refleja el dibujo de izquierda a derecha cuando el rayo golpea la cara opuesta.
        if ((lado && pasoX < 0) || (!lado && pasoY > 0)) u = 31 - u;
        // Evaluamos la luz en el punto de impacto, y temblor le aplica el pequeño parpadeo común de las antorchas.
        const candela = fuego(impactoX, impactoY) * temblor;
        // Damos distinto brillo a las dos orientaciones del muro y lo atenuamos con la distancia.
        const brillo = ((lado ? 0.87 : 0.75) + candela * 0.61) / (1 + distancia * 0.18);
        // La casilla 4 usa el sello abierto solo cuando han caído todos los guardianes.
        const material = tipo === 4
            ? puertas[Number(partida.caidos === partida.enemigos.length)] : muros[tipo];

        // Una pared muy cercana puede empezar fuera de pantalla. El límite superior excluye también la franja del marcador.
        for (let y = Math.max(0, Math.ceil(cima)); y < Math.min(VISTA, cima + alto); y++) {
            // Repartimos la textura a lo alto de la columna y dibujamos solo la parte que cabe en pantalla.
            const v = ((y - cima) * TEXTURA / alto) & 31;
            pantalla.pixeles[y * ANCHO + x] = luz(material[v * TEXTURA + u], brillo,
                candela * 52 + (tipo === 4 ? 12 : 3));
        }
    }
}

function objetos(partida, horizonte, dx, dy, px, py) {
    const j = partida.jugador;
    const visibles = [];
    function proyectar(objeto, sprite, alto, base, brillo) {
        // Pasamos de coordenadas del mapa a una dirección relativa a la posición del jugador.
        const x = objeto.x - j.x, y = objeto.y - j.y;
        // z mide cuánto queda por delante de la cámara. Descartamos lo que queda detrás o casi pegado.
        const z = x * dx + y * dy;
        if (z <= 0.14) return;
        // Proyectamos el desplazamiento lateral sobre la pantalla. Dividir por z hace que la perspectiva se estreche al fondo.
        const centro = ANCHO * (0.5 + (x * px + y * py) / (2 * PLANO * PLANO * z));
        // Calculamos cuántos píxeles ocupa una unidad del mundo a esta profundidad.
        const escala = VISTA / z;
        // Calculamos el tamaño en píxeles sin deformar la figura y la colocamos a la altura de su base.
        const h = Math.round(alto * escala), w = Math.round(h * sprite.ancho / sprite.alto);
        // Si el redondeo deja el dibujo en cero píxeles en alguno de sus ejes, no se verá.
        if (!w || !h) return;
        // Guardamos la esquina superior izquierda para usarla al copiar el sprite.
        // La parte de base decide cuánto se aleja el objeto del nivel del suelo.
        visibles.push({ z, sprite, h, w, brillo, izquierda: Math.round(centro - w / 2),
            arriba: Math.round(horizonte + (0.5 - base) * escala - h) });
    }

    for (const rival of partida.enemigos) {
        // Los guardianes derrotados se saltan antes de elegir dibujo o calcular su proyección.
        if (!rival.vida) continue;
        // Elegimos el dibujo del guardián según su fase. Cuando está a punto de golpear, brilla más.
        const pose = rival.destello > partida.tiempo ? 2 : Number(rival.fase === "carga");
        // El brillo sube una última vez durante los 180 ms antes del impacto, para señalar cuándo bloquear.
        const brillo = rival.fase !== "carga" ? 0.80 : rival.hasta - partida.tiempo < 0.18 ? 1.48 : 1.05;
        proyectar(rival, guardias[rival.tipo][pose], 0.91, 0, brillo);
    }
    // Las pociones salen cerca del suelo y las antorchas más arriba. Variamos la llama con el reloj.
    for (const objeto of partida.pociones) proyectar(objeto, pocion, 0.26, 0.02, 1.18);
    for (const antorcha of partida.antorchas) {
        // Multiplicar por 12 cambia el dibujo doce veces por segundo. Sumar la posición evita que todas las llamas coincidan.
        const fase = Math.floor(partida.tiempo * 12 + antorcha.x + antorcha.y) % llamas.length;
        proyectar(antorcha, llamas[fase], 0.37, 0.43, 1.5);
    }

    // Dibujamos primero lo lejano para que lo cercano pueda taparlo después.
    visibles.sort((a, b) => b.z - a.z);
    for (const { z, sprite, h, w, brillo, izquierda, arriba } of visibles) {
        // Atenuamos el brillo elegido para el objeto conforme aumenta la profundidad.
        const luzObjeto = brillo / (1 + z * 0.067);
        for (let x = Math.max(0, izquierda); x < Math.min(ANCHO, izquierda + w); x++) {
            // Si la pared de esta columna está más cerca, dejamos esa parte del objeto oculta.
            if (z >= profundidad[x]) continue;
            // Medimos la posición desde el borde izquierdo del objeto y la convertimos al ancho del sprite.
            const u = (x - izquierda) * sprite.ancho / w | 0;
            for (let y = Math.max(0, arriba); y < Math.min(VISTA, arriba + h); y++) {
                // Convertimos los píxeles de pantalla a coordenadas del dibujo original. Los ceros quedan transparentes.
                const c = sprite.pixeles[((y - arriba) * sprite.alto / h | 0) * sprite.ancho + u];
                if (c) pantalla.pixeles[y * ANCHO + x] = luz(c, luzObjeto, 4);
            }
        }
    }
}

// La espada y el brazo son capas de polígonos, con coordenadas relativas a su punto de giro.
const espada = [
    ["302932", [[-5,0],[-8,-53],[-4,-79],[4,-88],[9,-75],[8,-13],[5,0]]],
    ["a9a0a0", [[-4,-3],[-5,-54],[0,-78],[4,-84],[4,-5]]],
    ["6d666f", [[4,-84],[7,-74],[6,-10],[3,-4],[2,-41]]],
    ["e1cbb0", [[-4,-50],[0,-74],[4,-84],[1,-56],[-1,-10],[-3,-7]]],
    ["d7b172", [[-2,-30],[1,-39],[3,-30],[1,-23]]],
    ["392931", [[-18,-3],[-13,-7],[-5,-4],[5,-4],[14,-7],[19,-3],[17,1],[7,3],[-8,4],[-18,1]]],
    ["b58553", [[-16,-2],[-12,-5],[-5,-2],[7,-2],[15,-4],[17,-2],[12,0],[-12,1]]],
    ["624249", [[-4,2],[5,2],[5,23],[-4,24]]],
    ["9c705a", [[-4,20],[5,19],[7,24],[2,28],[-4,26]]],
    ["241b28", [[-13,13],[-5,7],[9,8],[17,13],[25,30],[41,49],[11,54],[-5,40],[-8,25]]],
    ["533947", [[-11,13],[-5,8],[8,9],[13,14],[12,22],[7,25],[-3,23],[-9,24]]],
    ["825e58", [[-10,13],[-4,9],[8,10],[11,13],[7,15],[-5,15]]],
    ["684b52", [[-6,25],[8,26],[14,21],[21,29],[34,47],[13,50],[1,38]]],
    ["af8869", [[-4,26],[8,27],[15,23],[17,25],[9,31],[-2,30]]]
];

function dibujarEspada(partida) {
    const { jugador: j, tiempo } = partida;
    // Aquí golpe es el tiempo transcurrido desde que arrancó la animación.
    const golpe = tiempo - j.ataque;
    // -Infinity representa guardia baja. Cualquier fecha real indica que la espada sigue levantada.
    const bloquea = j.guardia !== -Infinity;
    // El seno hace que el golpe empiece suave, llegue a su punto máximo y vuelva a reposo en 0,35 segundos.
    const corte = golpe >= 0 && golpe < 0.35 ? Math.sin(golpe / 0.35 * Math.PI) : 0;
    // Movemos y giramos la espada según la guardia, el golpe y el balanceo al caminar.
    const x = (bloquea ? 288 : 319) - corte * 104 + Math.sin(j.paso) * 2;
    const y = (bloquea ? 153 : 161) + corte * 7 + Math.cos(j.paso * 2) * 2;
    // En guardia la espada se queda más inclinada. Durante el ataque gira según el avance del corte.
    const angulo = bloquea ? -1.02 : -0.37 - corte * 1.48;
    const cos = Math.cos(angulo), sin = Math.sin(angulo);
    // Rotamos cada vértice alrededor del origen y luego lo llevamos a su posición en pantalla.
    for (const [tinta, forma] of espada) {
        poligono(pantalla, forma.map(([u, v]) => [x + cos * u - sin * v, y + sin * u + cos * v]), rgb(tinta));
    }
    // El trazo claro indica la parte más rápida del golpe. Una parada reciente añade chispas alrededor de la mira.
    if (corte > 0.6) {
        poligono(pantalla, [[106,108],[128,89],[180,74],[222,83],[182,81],[131,101]], rgb("c3a69c"));
    }
    if (j.parada > tiempo) {
        // Las chispas empiezan más lejos de la mira y se acercan conforme queda menos tiempo de parada.
        const radio = 9 + (j.parada - tiempo) * 46;
        for (const [cx, cy] of [[-1,-1],[0,-1],[1,-1],[1,0],[-1,0],[1,1],[-1,1]]) {
            rect(pantalla, ANCHO / 2 + cx * radio, VISTA / 2 + cy * radio, 3, 2, rgb("ffdc91"));
        }
    }
}

// Cada carácter ocupa 5 columnas y 7 filas. Cada número contiene cinco bits que dicen qué píxeles de esa fila se encienden.
const FONT = {
    A:[14,17,17,31,17,17,17], B:[30,17,17,30,17,17,30], C:[14,17,16,16,16,17,14],
    D:[30,17,17,17,17,17,30], E:[31,16,16,30,16,16,31], F:[31,16,16,30,16,16,16],
    G:[14,17,16,23,17,17,14], H:[17,17,17,31,17,17,17], I:[31,4,4,4,4,4,31],
    J:[7,2,2,2,18,18,12], K:[17,18,20,24,20,18,17], L:[16,16,16,16,16,16,31],
    M:[17,27,21,17,17,17,17], N:[17,25,21,19,17,17,17], O:[14,17,17,17,17,17,14],
    P:[30,17,17,30,16,16,16], Q:[14,17,17,17,21,18,13], R:[30,17,17,30,20,18,17],
    S:[15,16,16,14,1,1,30], T:[31,4,4,4,4,4,4], U:[17,17,17,17,17,17,14],
    V:[17,17,17,17,17,10,4], W:[17,17,17,17,21,27,17], X:[17,17,10,4,10,17,17],
    Y:[17,17,10,4,4,4,4], Z:[31,1,2,4,8,16,31],
    0:[14,17,19,21,25,17,14], 1:[4,12,4,4,4,4,14], 2:[14,17,1,2,4,8,31],
    3:[30,1,1,14,1,1,30], 4:[2,6,10,18,31,2,2], 5:[31,16,16,30,1,1,30],
    6:[14,16,16,30,17,17,14], 7:[31,1,2,4,8,8,8], 8:[14,17,17,14,17,17,14],
    9:[14,17,17,15,1,1,14], "/":[1,1,2,4,8,16,16]
};

function texto(cadena, x, y, escala, tinta) {
    for (const letra of cadena) {
        // Si la fuente no tiene dibujo para un carácter, reservamos su hueco y pasamos al siguiente.
        const filas = FONT[letra];
        if (filas) {
            for (let fila = 0; fila < 7; fila++) {
                for (let columna = 0; columna < 5; columna++) {
                    // La máscara empieza en el bit de la izquierda y se desplaza una posición por columna.
                    if (filas[fila] & (16 >> columna)) {
                        // Cada bit encendido se convierte en un cuadrado de escala por escala píxeles.
                        rect(pantalla, x + columna * escala, y + fila * escala, escala, escala, tinta);
                    }
                }
            }
        }
        // Avanzamos cinco columnas más una de separación, incluso para los espacios.
        x += 6 * escala;
    }
}

function centro(cadena, y, escala, tinta) {
    // Para centrar el texto, calculamos su ancho sin contar el hueco después de la última letra.
    texto(cadena, Math.round((ANCHO - (cadena.length * 6 - 1) * escala) / 2), y, escala, tinta);
}

function marcador(partida) {
    const { jugador: j, tiempo } = partida;
    // La franja inferior lleva la vida, el aguante y los guardianes. Su altura sale de restar VISTA al alto total.
    const pergamino = rgb("c8ac92");
    rect(pantalla, 0, VISTA, ANCHO, ALTO - VISTA, rgb("1b1721"));
    rect(pantalla, 0, VISTA, ANCHO, 1, rgb("866552"));
    rect(pantalla, 0, VISTA + 2, ANCHO, 1, rgb("392b38"));
    texto("VIDA", 12, 193, 1, pergamino);
    texto(String(j.vida), 102, 193, 1, pergamino);
    // Primero dibujamos el fondo de la barra y encima la parte que representa la vida restante.
    rect(pantalla, 12, 205, 107, 9, rgb("402a38"));
    // La barra de vida ocupa una parte de los 105 píxeles según la vida que te quede.
    rect(pantalla, 13, 206, Math.round(105 * j.vida / 100), 7, rgb("a24c54"));
    rect(pantalla, 13, 206, Math.round(105 * j.vida / 100), 1, rgb("d77570"));

    texto("AGUANTE", 143, 193, 1, pergamino);
    for (let i = 0; i < 3; i++) {
        // Las tres cajas de aguante arrancan separadas de 32 en 32 píxeles.
        const x = 143 + 32 * i;
        rect(pantalla, x, 205, 28, 9, rgb("483743"));
        // Cada punto entero llena una caja. La siguiente se va llenando durante los tres segundos de recuperación.
        const carga = i < j.aguante ? 1
            : i === j.aguante ? Math.max(0, 1 - (j.recuperarEn - tiempo) / 3) : 0;
        // Dejamos un píxel entre el fondo y el relleno, y recortamos la longitud a un número entero de píxeles.
        rect(pantalla, x + 1, 206, Math.floor(26 * carga), 7,
            rgb(i < j.aguante ? "b98553" : "71503e"));
        if (i < j.aguante) rect(pantalla, x + 1, 206, 26, 1, rgb("e1b572"));
    }
    texto("GUARDIANES", 273, 193, 1, pergamino);
    // Mostramos los guardianes derrotados y el total con una barra entre ambos números.
    texto(partida.caidos + " / " + partida.enemigos.length, 273, 205, 1, rgb("e4c8a9"));
}

function ambiente(partida) {
    const { jugador: j, tiempo } = partida;
    // Aquí usamos el tiempo que le queda al destello. Una fecha pasada se convierte en 0.
    const golpe = Math.max(0, j.impacto - tiempo);
    const cura = Math.max(0, j.cura - tiempo);
    // El grano cambia 22 veces por segundo. La distancia al borde, el ruido y las filas alternas ajustan el brillo.
    const fotograma = Math.floor(tiempo * 22);
    for (let y = 0; y < VISTA; y++) {
        const yBorde = Math.abs(y / VISTA - 0.5) * 2;
        for (let x = 0; x < ANCHO; x++) {
            // Buscamos el eje en que este píxel queda más lejos del centro para oscurecerlo hacia el borde.
            const d = Math.max(yBorde, Math.abs(x / ANCHO - 0.5) * 2);
            // Restar 0,5 centra el ruido en cero, así unas muestras oscurecen y otras aclaran.
            const grano = ruido(x, y, fotograma) - 0.5;
            // Elevar d al cubo deja el centro más claro. y % 2 oscurece ligeramente una de cada dos líneas.
            const brillo = 1 - d ** 3 * 0.35 + grano * 0.27 - (y % 2) * 0.055;
            let c = luz(pantalla.pixeles[y * ANCHO + x], brillo, Math.max(0, grano * 8));
            // El daño tiñe los bordes de rojo y las curas de verde. El efecto se debilita conforme pasa el tiempo.
            if (golpe || cura) {
                c = color(Math.min(255, (c >> 16) + golpe * d * 310),
                    Math.min(255, ((c >> 8) & 255) + cura * d * 95), c & 255);
            }
            pantalla.pixeles[y * ANCHO + x] = c;
        }
    }
}

function interfaz(partida) {
    marcador(partida);
    // En partida dibujamos la mira y, mientras esté vigente, un aviso corto encima.
    if (partida.estado === "juego") {
        const perla = rgb("d5baa4");
        rect(pantalla, ANCHO / 2 - 4, VISTA / 2, 2, 1, perla);
        rect(pantalla, ANCHO / 2 + 3, VISTA / 2, 2, 1, perla);
        rect(pantalla, ANCHO / 2, VISTA / 2 - 3, 1, 2, perla);
        if (partida.mensajeHasta > partida.tiempo) {
            // Cada letra ocupa seis píxeles contando la separación. Añadimos espacio a los lados del cartel.
            const ancho = partida.mensaje.length * 6 + 14;
            rect(pantalla, (ANCHO - ancho) / 2, 10, ancho, 15, rgb("251c2a"));
            centro(partida.mensaje, 14, 1, rgb("f0c18c"));
        }
        return;
    }

    // En los menús oscurecemos la vista para que destaque el cartel de inicio, pausa o resultado.
    for (let i = 0; i < ANCHO * VISTA; i++) pantalla.pixeles[i] = luz(pantalla.pixeles[i], 0.51);
    // Usamos el estado de la partida como clave para elegir el título y el texto de Enter.
    const titulos = { inicio: "CRIPTA DEL OCASO", pausa: "PAUSA", derrota: "HAS CAIDO", victoria: "LA CRIPTA HA CAIDO" };
    const entradas = { inicio: "ENTER PARA JUGAR", pausa: "ENTER PARA SEGUIR",
        derrota: "ENTER PARA REINTENTAR", victoria: "ENTER PARA VOLVER A JUGAR" };
    rect(pantalla, 43, 64, 298, 57, rgb("221a25"));
    rect(pantalla, 43, 64, 298, 1, rgb("997051"));
    rect(pantalla, 43, 120, 298, 1, rgb("997051"));
    centro(titulos[partida.estado], 74, 2, rgb("e1bd98"));
    centro(entradas[partida.estado], 98, 1, rgb("c98b66"));
}

function renderizar(partida, salida) {
    prepararLuz(partida.antorchas);
    const { jugador: j, tiempo } = partida;
    // Los dos primeros vectores son la dirección de la mirada y su perpendicular.
    // El horizonte se balancea al caminar y el brillo de las antorchas oscila con el tiempo.
    const dx = Math.cos(j.angulo), dy = Math.sin(j.angulo);
    const px = -dy * PLANO, py = dx * PLANO;
    // Centrar en VISTA / 2 deja arriba el techo y abajo el suelo. El seno desplaza esa división al caminar.
    const horizonte = Math.round(VISTA / 2 + Math.sin(j.paso * 2) * 1.6);
    // Mezclamos dos ritmos para que la intensidad de las antorchas oscile de forma menos uniforme.
    const temblor = 0.94 + Math.sin(tiempo * 11) * 0.08 + Math.sin(tiempo * 19) * 0.04;
    // Dibujamos por capas. Primero va el mundo, luego la espada y el filtro de ambiente, y al final el marcador y los avisos.
    planos(j, horizonte, dx, dy, px, py, temblor);
    paredes(partida, horizonte, dx, dy, px, py, temblor);
    objetos(partida, horizonte, dx, dy, px, py);
    dibujarEspada(partida);
    ambiente(partida);
    interfaz(partida);

    // Separamos los colores en bytes azul, verde y rojo. Ese es el orden que espera la imagen de Java.
    for (let i = 0, p = 0; i < pantalla.pixeles.length; i++) {
        const c = pantalla.pixeles[i];
        // p++ escribe en la posición actual y la avanza para el siguiente canal, tres veces por píxel.
        salida[p++] = c & 255;
        salida[p++] = (c >> 8) & 255;
        salida[p++] = c >> 16;
    }
}

// juego.js usa las dimensiones para crear el búfer y llama a renderizar para llenarlo.
module.exports = { ANCHO, ALTO, renderizar };
