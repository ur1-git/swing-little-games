// El modo estricto hace que ciertos errores, como asignar a una variable sin declarar, salten enseguida.
"use strict";

// Este archivo lleva las reglas y recibe los controles. pixel.js convierte el estado en una imagen.
const readline = require("node:readline");
// Sacamos estas tres propiedades del módulo de dibujo. Sus medidas se usan también para reservar memoria.
const { renderizar, ANCHO, ALTO } = require("./pixel");

// La vida y el aguante tienen tope. Los tiempos de recuperación y de parada perfecta van en segundos.
const MAX_VIDA = 100;
const MAX_AGUANTE = 3;
const RECUPERACION = 3;
// 0,18 segundos es lo que dura la ventana de defensa perfecta desde que subes la guardia.
const VENTANA_PARRY = 0.18;
// La espada busca a menos de 1,65 casillas. La distancia se mide desde el centro del jugador.
const ALCANCE = 1.65;
// El conjunto guarda las teclas que siguen pulsadas, aunque lleguen varios mensajes de la misma tecla.
const teclas = new Set();

function crearMapa() {
    // Empezamos con un bloque sólido de 29 columnas y 22 filas. 0 es suelo libre y los demás números son materiales.
    const mapa = Array.from({ length: 22 }, () => Array(29).fill(1));

    // Damos material a los muros de la sala, dejando intactos los huecos que ya existan.
    // Luego vaciamos el rectángulo interior poniendo sus casillas a 0.
    function sala(x, y, ancho, alto, muro) {
        // El borde incluye una casilla extra alrededor del rectángulo. Los límites de ese bucle son inclusivos.
        for (let fila = y - 1; fila <= y + alto; fila++) {
            for (let columna = x - 1; columna <= x + ancho; columna++) {
                // En JavaScript, 0 se interpreta como falso. Un hueco que dejó otra sala se conserva gracias a ese if.
                if (mapa[fila][columna]) mapa[fila][columna] = muro;
            }
        }
        // Aquí el límite superior se excluye, así quedan exactamente alto filas y ancho columnas de suelo.
        for (let fila = y; fila < y + alto; fila++) {
            for (let columna = x; columna < x + ancho; columna++) mapa[fila][columna] = 0;
        }
    }

    // Los dos primeros números son la esquina interior. Los dos siguientes dan el tamaño y el último el material.
    sala(2, 7, 7, 7, 1);
    sala(13, 6, 7, 9, 2);
    sala(12, 1, 8, 4, 3);
    sala(12, 16, 8, 4, 1);
    sala(22, 7, 5, 7, 3);
    // Abrimos pasillos de dos casillas de ancho para comunicar las salas. El 4 marca el sello de salida.
    for (let x = 9; x < 13; x++) mapa[10][x] = mapa[11][x] = 0;
    for (let x = 20; x < 22; x++) mapa[10][x] = mapa[11][x] = 0;
    // A esas alturas abrimos la conexión de las salas de arriba y abajo con la sala central.
    for (const y of [5, 15]) mapa[y][16] = mapa[y][17] = 0;
    // Primero va el índice y y luego x, como en una tabla de filas y columnas.
    mapa[10][27] = 4;
    return mapa;
}

const mapa = crearMapa();
// Las posiciones son coordenadas del mapa, con decimales para colocar la luz cerca de las paredes.
const antorchas = [
    { x: 5.3, y: 7.2 }, { x: 8.75, y: 8.4 }, { x: 7.6, y: 13.74 }, { x: 12.65, y: 10.2 },
    { x: 14.5, y: 6.24 }, { x: 18.7, y: 14.76 }, { x: 13.6, y: 3.8 },
    { x: 19.6, y: 2.2 }, { x: 15.6, y: 19.7 }, { x: 19.6, y: 17.1 },
    { x: 22.35, y: 7.24 }, { x: 26.65, y: 9.2 }, { x: 26.64, y: 12.2 }
];

// Cada guardián tiene vida, aspecto y fase. hasta marca cuándo puede cambiar de fase y destello cuándo deja de verse herido.
function enemigo(x, y, vida, tipo) {
    // La forma corta x, y guarda cada argumento en una propiedad del mismo nombre.
    return { x, y, vida, tipo, fase: "alerta", hasta: 0, destello: 0 };
}

function nuevaPartida() {
    // El mapa y las antorchas se comparten entre rondas. Enemigos, pociones y jugador se crean de nuevo.
    return {
        mapa,
        antorchas,
        // Los tres primeros necesitan dos golpes y el último tres. tipo distingue las dos apariencias y velocidades.
        enemigos: [enemigo(7.7, 10.65, 2, 0), enemigo(14.5, 2.35, 2, 1),
            enemigo(17.5, 18.3, 2, 0), enemigo(25.1, 10.7, 3, 1)],
        // Estas posiciones se cargan de nuevo tras una victoria o derrota para que las pociones reaparezcan.
        pociones: [{ x: 7.45, y: 8.15 }, { x: 18.55, y: 8.35 }, { x: 13.4, y: 18.6 }],
        // El ángulo va en radianes. Usamos Infinity para eventos que no están programados
        // y -Infinity para una guardia inactiva o un ataque anterior que aún no ha ocurrido.
        jugador: { x: 3.55, y: 10.4, angulo: 0.055, vida: MAX_VIDA, aguante: MAX_AGUANTE,
            // recuperarEn y golpeEn son citas futuras. impacto, parada y cura indican hasta cuándo se dibuja cada destello.
            recuperarEn: Infinity, guardia: -Infinity, ataque: -Infinity, golpeEn: Infinity,
            paso: 0, impacto: 0, parada: 0, cura: 0 },
        // tiempo es el reloj de la partida. mensajeHasta indica cuándo se oculta el texto del aviso.
        tiempo: 0, caidos: 0, estado: "inicio", mensaje: "", mensajeHasta: 0
    };
}

// Esta variable apunta a la ronda actual. Al reiniciar la sustituimos por otro objeto entero.
let partida = nuevaPartida();

function pared(x, y) {
    // Bajamos las coordenadas a índices de casilla. Fuera del mapa contamos todo como pared.
    const fila = mapa[Math.floor(y)];
    // El ternario comprueba primero si existe la fila. ?? usa 1 si falta la columna y conserva el 0 del suelo.
    return fila ? fila[Math.floor(x)] ?? 1 : 1;
}

function hueco(x, y, radio) {
    // Comprobamos las cuatro esquinas de la caja del personaje para que su cuerpo no se meta en un muro.
    return !pared(x - radio, y - radio) && !pared(x - radio, y + radio)
        && !pared(x + radio, y - radio) && !pared(x + radio, y + radio);
}

function desplazar(objeto, dx, dy, radio) {
    // Probamos X e Y por separado. Así puedes deslizarte a lo largo del muro aunque un eje esté bloqueado.
    if (hueco(objeto.x + dx, objeto.y, radio)) objeto.x += dx;
    // Al probar el eje Y ya contamos cualquier cambio en X que haya permitido la primera condición.
    if (hueco(objeto.x, objeto.y + dy, radio)) objeto.y += dy;
}

function visible(desde, hasta, distancia) {
    // Recorremos el segmento entre los dos personajes a saltos de como mucho una décima de casilla.
    // Si algún punto cae en una pared, esta corta la línea de visión.
    const pasos = Math.ceil(distancia * 10);
    for (let paso = 1; paso < pasos; paso++) {
        // Usamos una fracción entre 0 y 1 para sacar un punto intermedio. Los dos extremos se omiten.
        const proporcion = paso / pasos;
        if (pared(desde.x + (hasta.x - desde.x) * proporcion,
            desde.y + (hasta.y - desde.y) * proporcion)) return false;
    }
    return true;
}

function aviso(mensaje, duracion = 1.45) {
    // Guardamos el aviso y el instante del juego en que debe desaparecer.
    partida.mensaje = mensaje;
    partida.mensajeHasta = partida.tiempo + duracion;
}

function golpear() {
    const j = partida.jugador;
    // Buscamos el rival vivo más cercano que esté al alcance, delante y sin una pared por medio.
    let objetivo;
    // Empezamos con el alcance máximo. Cada rival mejor colocado reduce el límite para el resto del bucle.
    let cercana = ALCANCE;
    for (const rival of partida.enemigos) {
        const dx = rival.x - j.x, dy = rival.y - j.y;
        const distancia = Math.hypot(dx, dy);
        // El producto escalar dividido por la distancia da el coseno del ángulo con la mirada.
        // Cuanto más cerca de 1, más de frente queda el rival.
        const alineacion = (dx * Math.cos(j.angulo) + dy * Math.sin(j.angulo)) / distancia;
        // El umbral 0,78 recorta el área a un cono delante de la cámara. visible elimina objetivos tras un muro.
        if (rival.vida > 0 && distancia < cercana && alineacion > 0.78 && visible(j, rival, distancia)) {
            // Nos quedamos con este candidato de momento. Un guardián válido más cercano todavía puede reemplazarlo.
            objetivo = rival;
            cercana = distancia;
        }
    }
    if (!objetivo) return;
    // El ataque quita un punto y hace destellar al guardián durante un instante.
    objetivo.vida--;
    objetivo.destello = partida.tiempo + 0.15;
    // Al derrotar al último guardián, avisamos que ya se puede llegar al sello.
    if (objetivo.vida === 0) {
        partida.caidos++;
        // Comparar con la longitud permite que la condición siga funcionando si cambia la cantidad de guardianes.
        if (partida.caidos === partida.enemigos.length) aviso("EL SELLO SE HA ROTO", 3);
    } else if (objetivo.fase !== "carga") {
        // Si sobrevive y no estaba cargando, lo empujamos 0,20 casillas si el mapa lo permite y lo aturdimos.
        // Al dividir por cercana normalizamos la dirección. El 0,20 marca la longitud de ese empujón.
        const empuje = 0.20 / cercana;
        desplazar(objetivo, (objetivo.x - j.x) * empuje, (objetivo.y - j.y) * empuje, 0.18);
        objetivo.fase = "aturdido";
        objetivo.hasta = partida.tiempo + 0.36;
    }
}

function recibirGolpe(rival, distancia) {
    // Leemos tiempo directamente y damos al jugador el nombre corto j dentro de esta función.
    const { tiempo, jugador: j } = partida;
    // El golpe rival solo llega si está cerca y no hay un muro entre los dos.
    if (distancia > 1.42 || !visible(j, rival, distancia)) return;
    const dx = rival.x - j.x, dy = rival.y - j.y;
    // Comprobamos si el golpe viene del frente. La defensa solo funciona en ese caso.
    const delante = (dx * Math.cos(j.angulo) + dy * Math.sin(j.angulo)) / distancia > 0.28;
    // Si levantaste la guardia en los últimos 180 ms, haces un parry y aturdes al rival.
    if (delante && tiempo - j.guardia <= VENTANA_PARRY) {
        // La parada perfecta produce chispas durante 0,34 segundos y deja al rival aturdido un poco más.
        j.parada = tiempo + 0.34;
        rival.fase = "aturdido";
        rival.hasta = tiempo + 0.95;
        aviso("PARRY PERFECTO");
    } else if (delante && j.guardia !== -Infinity && j.aguante > 0) {
        // Una guardia más antigua gasta un punto. Al gastar el primero arranca el reloj de recuperación.
        if (j.aguante === MAX_AGUANTE) j.recuperarEn = tiempo + RECUPERACION;
        // Mantener la guardia puede parar varios golpes, pero cada bloqueo normal consume un punto.
        j.aguante--;
        j.parada = tiempo + 0.15;
        aviso("BLOQUEO");
    } else {
        // Si la defensa falla, perdemos vida y marcamos cuánto dura el destello de daño.
        j.vida = Math.max(0, j.vida - 24);
        j.impacto = tiempo + 0.29;
        // Solo aparece «SIN AGUANTE» cuando tenías la guardia levantada y el golpe venía de frente.
        if (delante && j.guardia !== -Infinity) aviso("SIN AGUANTE");
        if (j.vida === 0) partida.estado = "derrota";
    }
}

function actualizarRival(rival, dt) {
    // Los guardianes derrotados se quedan fuera de la simulación.
    if (rival.vida === 0) return;
    const { tiempo, jugador: j } = partida;
    const dx = j.x - rival.x, dy = j.y - rival.y, distancia = Math.hypot(dx, dy);
    // Una vez que prepara su ataque, espera hasta el instante de impacto y luego se recupera.
    if (rival.fase === "carga") {
        if (tiempo >= rival.hasta) {
            // Fijamos primero la recuperación. Si el jugador hace un parry, recibirGolpe puede sustituirla por el aturdimiento.
            rival.fase = "recupera";
            rival.hasta = tiempo + 0.92;
            recibirGolpe(rival, distancia);
        }
        return;
    }
    // Fuera de la carga, solo actúa al acabar su espera, si estás cerca y te puede ver.
    if (tiempo < rival.hasta || distancia > 5.4 || !visible(rival, j, distancia)) return;
    // De cerca prepara el golpe. De lejos avanza hacia ti a la velocidad que le toca por tipo.
    if (distancia < 1.25) {
        rival.fase = "carga";
        // El jugador tiene 0,68 segundos para reaccionar desde que empieza la animación de ataque.
        rival.hasta = tiempo + 0.68;
    } else {
        rival.fase = "marcha";
        // Multiplicamos la velocidad por dt y dividimos por la distancia. Así dx y dy juntos recorren el paso previsto.
        const paso = (rival.tipo ? 1.12 : 1.25) * dt / distancia;
        desplazar(rival, dx * paso, dy * paso, 0.18);
    }
}

function actualizar(dt) {
    // Solo avanza el reloj del juego mientras estás jugando. dt trae los segundos desde el paso anterior.
    if (partida.estado !== "juego") return;
    // Todas las fechas del combate se miden con este reloj, que se congela al pausar.
    partida.tiempo += dt;
    const { tiempo, jugador: j } = partida;
    // Las teclas opuestas se cancelan al restar sus valores. Las flechas giran y WASD mueve.
    j.angulo += (Number(teclas.has("right")) - Number(teclas.has("left"))) * dt * 2.2;
    // Number convierte true y false en 1 y 0. Los posibles resultados de cada eje son -1, 0 y 1.
    const avance = Number(teclas.has("w")) - Number(teclas.has("s"));
    const lateral = Number(teclas.has("d")) - Number(teclas.has("a"));
    if (avance || lateral) {
        // Normalizamos con hypot para que moverse en diagonal no sea más rápido. Con la guardia arriba vas más despacio.
        const distancia = dt * (j.guardia === -Infinity ? 2.7 : 1.75) / Math.hypot(avance, lateral);
        // El coseno y el seno forman la dirección hacia delante. A partir de ambos sale también la dirección lateral.
        const cos = Math.cos(j.angulo), sen = Math.sin(j.angulo);
        const x = j.x, y = j.y;
        // Giramos el avance y el desplazamiento lateral según la mirada. El balanceo se basa en lo que sí lograste avanzar.
        desplazar(j, (cos * avance - sen * lateral) * distancia, (sen * avance + cos * lateral) * distancia, 0.19);
        // hypot mide el desplazamiento real. Si chocaste y no te moviste, el balanceo tampoco avanza.
        j.paso += Math.hypot(j.x - x, j.y - y) * 7;
    }

    // Recuperamos un punto cuando toca y dejamos programado el siguiente solo si queda sitio.
    if (j.aguante < MAX_AGUANTE && tiempo >= j.recuperarEn) {
        j.aguante++;
        // Sumamos al plazo anterior para mantener el ritmo. Con el aguante lleno no hay otro plazo.
        j.recuperarEn = j.aguante < MAX_AGUANTE ? j.recuperarEn + RECUPERACION : Infinity;
    }
    // El daño de la espada llega un poco después del clic. Tras resolverlo queda sin golpe pendiente.
    if (tiempo >= j.golpeEn) {
        golpear();
        j.golpeEn = Infinity;
    }
    for (const rival of partida.enemigos) {
        actualizarRival(rival, dt);
        // Si mueres, salimos antes de actualizar más guardianes o recoger una poción en ese mismo paso.
        if (partida.estado === "derrota") return;
    }
    // Recorremos las pociones al revés para poder borrar una sin saltarnos la siguiente.
    // Solo se recoge si te falta vida y estás lo bastante cerca.
    for (let i = partida.pociones.length - 1; i >= 0; i--) {
        const pocion = partida.pociones[i];
        if (j.vida < MAX_VIDA && Math.hypot(j.x - pocion.x, j.y - pocion.y) < 0.48) {
            // La poción cura hasta 35 puntos. Math.min evita que la vida pase del máximo.
            j.vida = Math.min(MAX_VIDA, j.vida + 35);
            j.cura = tiempo + 0.46;
            // Quitamos una sola entrada en la posición i. En el siguiente fotograma ya no aparece esa botella.
            partida.pociones.splice(i, 1);
            aviso("POCION DE VIDA");
        }
    }

    // Ganas cuando te acercas al sello con todos los guardianes derrotados.
    if (Math.hypot(j.x - 26.68, j.y - 10.5) < 0.48 && partida.caidos === partida.enemigos.length) {
        partida.estado = "victoria";
    }
}

function recibir(linea) {
    // Java manda líneas como «down w» o «look 12». Separamos la orden de su argumento si lo hay.
    const [orden, valor] = linea.split(" ");
    const j = partida.jugador;
    // Limpiamos teclas y guardia para que no se queden activas al perder el foco.
    if (orden === "pause") {
        // Si llega Esc estando en el menú, el estado del menú se conserva aunque limpiemos las teclas.
        if (partida.estado === "juego") partida.estado = "pausa";
        teclas.clear();
        j.guardia = -Infinity;
        return;
    }
    // Enter arranca o reanuda. Si la ronda ya acabó, crea otra antes de pasar a jugar.
    if (orden === "enter") {
        if (partida.estado === "juego") return;
        // Para reanudar conservamos todo el estado. Solo se crea una ronda nueva si la anterior llegó a un resultado.
        if (partida.estado === "victoria" || partida.estado === "derrota") partida = nuevaPartida();
        partida.estado = "juego";
        teclas.clear();
        return;
    }
    if (partida.estado !== "juego") return;
    // El resto de los mandos solo se aplica mientras la partida está en marcha.
    switch (orden) {
        // Set.add deja la tecla activa aunque el sistema repita la pulsación. delete la suelta.
        case "down": teclas.add(valor); break;
        case "up": teclas.delete(valor); break;
        // Convertimos los píxeles de movimiento en radianes y descartamos valores inválidos.
        case "look":
            // Convertimos primero el argumento de texto a número. Si queda NaN o infinito, ignoramos el movimiento.
            if (Number.isFinite(Number(valor))) j.angulo += Number(valor) * 0.005;
            break;
        // Guardamos cuándo se levantó la guardia para saber si el bloqueo cae en la ventana del parry.
        case "block":
            // Si ya estaba levantada, conservamos la fecha original. Repetir block no reinicia la ventana del parry.
            if (j.guardia === -Infinity) j.guardia = partida.tiempo;
            break;
        // Volvemos al valor que representa la guardia baja.
        case "release": j.guardia = -Infinity; break;
        // Se puede atacar con la guardia baja y al menos 420 ms después de iniciar el ataque anterior.
        case "attack":
            if (j.guardia === -Infinity && partida.tiempo - j.ataque >= 0.42) {
                j.ataque = partida.tiempo;
                // Reservamos el impacto para 105 ms después de arrancar la animación.
                j.golpeEn = partida.tiempo + 0.105;
            }
            break;
        default: break;
    }
}

function ejecutar() {
    // Leemos una orden por línea desde Java. Si se cierra la entrada, este proceso acaba.
    // terminal: false indica que leemos desde una tubería de texto simple. Node entrega a recibir la línea sin el salto final.
    readline.createInterface({ input: process.stdin, terminal: false })
        .on("line", recibir)
        .on("close", () => process.exit(0));

    // Reutilizamos un búfer con tres bytes por píxel. stdout lleva solo la imagen en bruto.
    let anterior = Date.now();
    // Esta bandera indica que podemos mandar otro fotograma sin seguir engordando la cola.
    let listo = true;
    // El tamaño coincide con lo que Java espera en readFully. Entre imágenes no hay cabeceras.
    const imagen = Buffer.alloc(ANCHO * ALTO * 3);
    // Si la tubería se llena, esperamos a drain antes de escribir otra imagen.
    // EPIPE indica que Java cerró el otro extremo de la tubería.
    process.stdout.on("drain", () => { listo = true; });
    process.stdout.on("error", (error) => {
        if (error.code === "EPIPE") process.exit(0);
        throw error;
    });
    // El bucle intenta avanzar cada 33 ms. Date.now mide cuánto pasó realmente entre vueltas.
    setInterval(() => {
        const ahora = Date.now();
        // Convertimos milisegundos a segundos y ponemos tope al paso para evitar saltos grandes si el reloj se retrasa.
        actualizar(Math.min(0.06, (ahora - anterior) / 1000));
        // Actualizamos la referencia de tiempo aunque ese turno no escriba un fotograma.
        anterior = ahora;
        // La partida sigue avanzando aunque haya que saltarse algún fotograma para no llenar la cola.
        if (listo) {
            renderizar(partida, imagen);
            // write devuelve false cuando nos pide esperar a que la cola de salida se vacíe lo suficiente.
            listo = process.stdout.write(imagen);
        }
    }, 33);
}

// Arrancamos el reloj solo al ejecutar este archivo directamente. Al importarlo se pueden usar las funciones por separado.
if (require.main === module) ejecutar();
// El getter lee la ronda actual en cada acceso, incluso cuando Enter haya sustituido el objeto anterior.
module.exports = { nuevaPartida, recibir, actualizar, get partida() { return partida; } };
