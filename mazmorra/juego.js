"use strict";

const readline = require("node:readline");
const { renderizar, ANCHO, ALTO } = require("./pixel");

const MAX_VIDA = 100;
const MAX_AGUANTE = 3;
const RECUPERACION = 3;
const VENTANA_PARRY = 0.18;
const ALCANCE = 1.65;
const teclas = new Set();

function crearMapa() {
    const mapa = Array.from({ length: 22 }, () => Array(29).fill(1));

    function sala(x, y, ancho, alto, muro) {
        for (let fila = y - 1; fila <= y + alto; fila++) {
            for (let columna = x - 1; columna <= x + ancho; columna++) {
                if (mapa[fila][columna]) mapa[fila][columna] = muro;
            }
        }
        for (let fila = y; fila < y + alto; fila++) {
            for (let columna = x; columna < x + ancho; columna++) mapa[fila][columna] = 0;
        }
    }

    sala(2, 7, 7, 7, 1);
    sala(13, 6, 7, 9, 2);
    sala(12, 1, 8, 4, 3);
    sala(12, 16, 8, 4, 1);
    sala(22, 7, 5, 7, 3);
    for (let x = 9; x < 13; x++) mapa[10][x] = mapa[11][x] = 0;
    for (let x = 20; x < 22; x++) mapa[10][x] = mapa[11][x] = 0;
    for (const y of [5, 15]) mapa[y][16] = mapa[y][17] = 0;
    mapa[10][27] = 4;
    return mapa;
}

const mapa = crearMapa();
const antorchas = [
    { x: 5.3, y: 7.2 }, { x: 8.75, y: 8.4 }, { x: 7.6, y: 13.74 }, { x: 12.65, y: 10.2 },
    { x: 14.5, y: 6.24 }, { x: 18.7, y: 14.76 }, { x: 13.6, y: 3.8 },
    { x: 19.6, y: 2.2 }, { x: 15.6, y: 19.7 }, { x: 19.6, y: 17.1 },
    { x: 22.35, y: 7.24 }, { x: 26.65, y: 9.2 }, { x: 26.64, y: 12.2 }
];

function enemigo(x, y, vida, tipo) {
    return { x, y, vida, tipo, fase: "alerta", hasta: 0, destello: 0 };
}

function nuevaPartida() {
    return {
        mapa,
        antorchas,
        enemigos: [enemigo(7.7, 10.65, 2, 0), enemigo(14.5, 2.35, 2, 1),
            enemigo(17.5, 18.3, 2, 0), enemigo(25.1, 10.7, 3, 1)],
        pociones: [{ x: 7.45, y: 8.15 }, { x: 18.55, y: 8.35 }, { x: 13.4, y: 18.6 }],
        jugador: { x: 3.55, y: 10.4, angulo: 0.055, vida: MAX_VIDA, aguante: MAX_AGUANTE,
            recuperarEn: Infinity, guardia: -Infinity, ataque: -Infinity, golpeEn: Infinity,
            paso: 0, impacto: 0, parada: 0, cura: 0 },
        tiempo: 0, caidos: 0, estado: "inicio", mensaje: "", mensajeHasta: 0
    };
}

let partida = nuevaPartida();

function pared(x, y) {
    const fila = mapa[Math.floor(y)];
    return fila ? fila[Math.floor(x)] ?? 1 : 1;
}

function hueco(x, y, radio) {
    return !pared(x - radio, y - radio) && !pared(x - radio, y + radio)
        && !pared(x + radio, y - radio) && !pared(x + radio, y + radio);
}

function desplazar(objeto, dx, dy, radio) {
    if (hueco(objeto.x + dx, objeto.y, radio)) objeto.x += dx;
    if (hueco(objeto.x, objeto.y + dy, radio)) objeto.y += dy;
}

function visible(desde, hasta, distancia) {
    const pasos = Math.ceil(distancia * 10);
    for (let paso = 1; paso < pasos; paso++) {
        const proporcion = paso / pasos;
        if (pared(desde.x + (hasta.x - desde.x) * proporcion,
            desde.y + (hasta.y - desde.y) * proporcion)) return false;
    }
    return true;
}

function aviso(mensaje, duracion = 1.45) {
    partida.mensaje = mensaje;
    partida.mensajeHasta = partida.tiempo + duracion;
}

function golpear() {
    const j = partida.jugador;
    let objetivo;
    let cercana = ALCANCE;
    for (const rival of partida.enemigos) {
        const dx = rival.x - j.x, dy = rival.y - j.y;
        const distancia = Math.hypot(dx, dy);
        const alineacion = (dx * Math.cos(j.angulo) + dy * Math.sin(j.angulo)) / distancia;
        if (rival.vida > 0 && distancia < cercana && alineacion > 0.78 && visible(j, rival, distancia)) {
            objetivo = rival;
            cercana = distancia;
        }
    }
    if (!objetivo) return;
    objetivo.vida--;
    objetivo.destello = partida.tiempo + 0.15;
    if (objetivo.vida === 0) {
        partida.caidos++;
        if (partida.caidos === partida.enemigos.length) aviso("EL SELLO SE HA ROTO", 3);
    } else if (objetivo.fase !== "carga") {
        const empuje = 0.20 / cercana;
        desplazar(objetivo, (objetivo.x - j.x) * empuje, (objetivo.y - j.y) * empuje, 0.18);
        objetivo.fase = "aturdido";
        objetivo.hasta = partida.tiempo + 0.36;
    }
}

function recibirGolpe(rival, distancia) {
    const { tiempo, jugador: j } = partida;
    if (distancia > 1.42 || !visible(j, rival, distancia)) return;
    const dx = rival.x - j.x, dy = rival.y - j.y;
    const delante = (dx * Math.cos(j.angulo) + dy * Math.sin(j.angulo)) / distancia > 0.28;
    if (delante && tiempo - j.guardia <= VENTANA_PARRY) {
        j.parada = tiempo + 0.34;
        rival.fase = "aturdido";
        rival.hasta = tiempo + 0.95;
        aviso("PARRY PERFECTO");
    } else if (delante && j.guardia !== -Infinity && j.aguante > 0) {
        if (j.aguante === MAX_AGUANTE) j.recuperarEn = tiempo + RECUPERACION;
        j.aguante--;
        j.parada = tiempo + 0.15;
        aviso("BLOQUEO");
    } else {
        j.vida = Math.max(0, j.vida - 24);
        j.impacto = tiempo + 0.29;
        if (delante && j.guardia !== -Infinity) aviso("SIN AGUANTE");
        if (j.vida === 0) partida.estado = "derrota";
    }
}

function actualizarRival(rival, dt) {
    if (rival.vida === 0) return;
    const { tiempo, jugador: j } = partida;
    const dx = j.x - rival.x, dy = j.y - rival.y, distancia = Math.hypot(dx, dy);
    if (rival.fase === "carga") {
        if (tiempo >= rival.hasta) {
            rival.fase = "recupera";
            rival.hasta = tiempo + 0.92;
            recibirGolpe(rival, distancia);
        }
        return;
    }
    if (tiempo < rival.hasta || distancia > 5.4 || !visible(rival, j, distancia)) return;
    if (distancia < 1.25) {
        rival.fase = "carga";
        rival.hasta = tiempo + 0.68;
    } else {
        rival.fase = "marcha";
        const paso = (rival.tipo ? 1.12 : 1.25) * dt / distancia;
        desplazar(rival, dx * paso, dy * paso, 0.18);
    }
}

function actualizar(dt) {
    if (partida.estado !== "juego") return;
    partida.tiempo += dt;
    const { tiempo, jugador: j } = partida;
    j.angulo += (Number(teclas.has("right")) - Number(teclas.has("left"))) * dt * 2.2;
    const avance = Number(teclas.has("w")) - Number(teclas.has("s"));
    const lateral = Number(teclas.has("d")) - Number(teclas.has("a"));
    if (avance || lateral) {
        const distancia = dt * (j.guardia === -Infinity ? 2.7 : 1.75) / Math.hypot(avance, lateral);
        const cos = Math.cos(j.angulo), sen = Math.sin(j.angulo);
        const x = j.x, y = j.y;
        desplazar(j, (cos * avance - sen * lateral) * distancia, (sen * avance + cos * lateral) * distancia, 0.19);
        j.paso += Math.hypot(j.x - x, j.y - y) * 7;
    }

    if (j.aguante < MAX_AGUANTE && tiempo >= j.recuperarEn) {
        j.aguante++;
        j.recuperarEn = j.aguante < MAX_AGUANTE ? j.recuperarEn + RECUPERACION : Infinity;
    }
    if (tiempo >= j.golpeEn) {
        golpear();
        j.golpeEn = Infinity;
    }
    for (const rival of partida.enemigos) {
        actualizarRival(rival, dt);
        if (partida.estado === "derrota") return;
    }
    for (let i = partida.pociones.length - 1; i >= 0; i--) {
        const pocion = partida.pociones[i];
        if (j.vida < MAX_VIDA && Math.hypot(j.x - pocion.x, j.y - pocion.y) < 0.48) {
            j.vida = Math.min(MAX_VIDA, j.vida + 35);
            j.cura = tiempo + 0.46;
            partida.pociones.splice(i, 1);
            aviso("POCION DE VIDA");
        }
    }

    if (Math.hypot(j.x - 26.68, j.y - 10.5) < 0.48 && partida.caidos === partida.enemigos.length) {
        partida.estado = "victoria";
    }
}

function recibir(linea) {
    const [orden, valor] = linea.split(" ");
    const j = partida.jugador;
    if (orden === "pause") {
        if (partida.estado === "juego") partida.estado = "pausa";
        teclas.clear();
        j.guardia = -Infinity;
        return;
    }
    if (orden === "enter") {
        if (partida.estado === "juego") return;
        if (partida.estado === "victoria" || partida.estado === "derrota") partida = nuevaPartida();
        partida.estado = "juego";
        teclas.clear();
        return;
    }
    if (partida.estado !== "juego") return;
    switch (orden) {
        case "down": teclas.add(valor); break;
        case "up": teclas.delete(valor); break;
        case "look":
            if (Number.isFinite(Number(valor))) j.angulo += Number(valor) * 0.005;
            break;
        case "block":
            if (j.guardia === -Infinity) j.guardia = partida.tiempo;
            break;
        case "release": j.guardia = -Infinity; break;
        case "attack":
            if (j.guardia === -Infinity && partida.tiempo - j.ataque >= 0.42) {
                j.ataque = partida.tiempo;
                j.golpeEn = partida.tiempo + 0.105;
            }
            break;
        default: break;
    }
}

function ejecutar() {
    readline.createInterface({ input: process.stdin, terminal: false })
        .on("line", recibir)
        .on("close", () => process.exit(0));

    let anterior = Date.now();
    let listo = true;
    const imagen = Buffer.alloc(ANCHO * ALTO * 3);
    process.stdout.on("drain", () => { listo = true; });
    process.stdout.on("error", (error) => {
        if (error.code === "EPIPE") process.exit(0);
        throw error;
    });
    setInterval(() => {
        const ahora = Date.now();
        actualizar(Math.min(0.06, (ahora - anterior) / 1000));
        anterior = ahora;
        if (listo) {
            renderizar(partida, imagen);
            listo = process.stdout.write(imagen);
        }
    }, 33);
}

if (require.main === module) ejecutar();
module.exports = { nuevaPartida, recibir, actualizar, get partida() { return partida; } };
