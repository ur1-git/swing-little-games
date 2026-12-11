#!/usr/bin/env python3
"""Crea una distribución de JuegosSwing con el ejecutable oficial de Node.js."""

import argparse
import hashlib
import shutil
import subprocess
import tarfile
import tempfile
import urllib.request
import zipfile
from pathlib import Path


# Buscamos el proyecto a partir de este script, así se puede invocar desde otra carpeta.
PROYECTO = Path(__file__).resolve().parent
VERSION_NODE = "24.24.0"
# Cada plataforma tiene su formato y su huella SHA-256 esperada para esta versión de Node.
PUBLICACIONES = {
    "linux-x64": (
        "tar.xz",
        "e18f625c59096773a08eabc889e41a9b44a265478ca3ad36441b66f8216dde17",
    ),
    "win-x64": (
        "zip",
        "97cde0e6f2bfc44422cdb37ea507ca06f257b8bd70852ee532d44684e46561fc",
    ),
}


def extraer_node(archivo, plataforma, runtime):
    # Los dos archivos tienen una carpeta raíz. De dentro sacamos solo Node y su licencia.
    raiz = f"node-v{VERSION_NODE}-{plataforma}"
    if plataforma == "win-x64":
        # En Windows, node.exe está directamente dentro de esa carpeta.
        with zipfile.ZipFile(archivo) as paquete:
            for nombre in ("node.exe", "LICENSE"):
                with paquete.open(f"{raiz}/{nombre}") as entrada:
                    with (runtime / nombre).open("wb") as salida:
                        shutil.copyfileobj(entrada, salida)
    else:
        # En Linux, el ejecutable está en bin/node. Lo dejamos al lado de LICENSE en runtime.
        with tarfile.open(archivo, "r:xz") as paquete:
            for origen, nombre in (("bin/node", "node"), ("LICENSE", "LICENSE")):
                with paquete.extractfile(f"{raiz}/{origen}") as entrada:
                    with (runtime / nombre).open("wb") as salida:
                        shutil.copyfileobj(entrada, salida)
        # 0o755 permite ejecutar Node después de descomprimir el paquete.
        (runtime / "node").chmod(0o755)


def construir(plataforma, archivo_node, salida):
    extension, esperado = PUBLICACIONES[plataforma]
    nombre_node = f"node-v{VERSION_NODE}-{plataforma}.{extension}"
    # Todo el montaje se hace en una carpeta temporal que se limpia al salir, incluso si hay un error.
    with tempfile.TemporaryDirectory(prefix="juegosswing-") as temporal:
        trabajo = Path(temporal)
        # Si ya nos pasaron el archivo oficial, lo usamos desde su ruta. Si falta, lo descargamos al temporal.
        if archivo_node is None:
            archivo_node = trabajo / nombre_node
            url = f"https://nodejs.org/dist/v{VERSION_NODE}/{nombre_node}"
            with urllib.request.urlopen(url, timeout=60) as remoto, archivo_node.open("wb") as local:
                shutil.copyfileobj(remoto, local)
        # Calculamos la huella en bloques de 1 MiB para no tener que cargar todo el archivo en memoria.
        # iter deja de pedir bloques cuando read devuelve bytes vacíos al llegar al final.
        verificado = hashlib.sha256()
        with archivo_node.open("rb") as archivo:
            for bloque in iter(lambda: archivo.read(1024 * 1024), b""):
                verificado.update(bloque)
        # Si la huella no coincide, paramos antes de extraer o empaquetar nada.
        if verificado.hexdigest() != esperado:
            raise SystemExit(f"El SHA-256 de {archivo_node} no coincide con {nombre_node}.")

        # Montamos el directorio que verá el usuario al descomprimir. Incluye Node, el juego JS y los iconos.
        nombre = f"JuegosSwing-{plataforma}"
        carpeta = trabajo / nombre
        runtime = carpeta / "runtime"
        runtime.mkdir(parents=True)
        extraer_node(archivo_node, plataforma, runtime)
        shutil.copytree(PROYECTO / "mazmorra", carpeta / "mazmorra", ignore=shutil.ignore_patterns("__pycache__"))
        shutil.copytree(PROYECTO / "imagenes", carpeta / "imagenes")
        # Compilamos a Java 8 en una carpeta aparte y metemos solo las clases en el JAR.
        # check=True detiene el empaquetado si javac o jar fallan.
        clases = trabajo / "clases"
        clases.mkdir()
        fuentes = sorted((PROYECTO / "src" / "juegos").glob("*.java"))
        subprocess.run(["javac", "--release", "8", "-Xlint:-options", "-encoding", "UTF-8",
                        "-d", str(clases), *map(str, fuentes)], check=True)
        subprocess.run(["jar", "cfe", str(carpeta / "JuegosSwing.jar"), "juegos.Lanzador",
                        "-C", str(clases), "."], check=True)

        # Los dos lanzadores cambian a su propia carpeta para que el JAR encuentre runtime, mazmorra e imagenes.
        windows = plataforma == "win-x64"
        if windows:
            inicio = carpeta / "iniciar.cmd"
            # En Windows usamos líneas CRLF. cd /d también cambia de unidad si hace falta.
            inicio.write_bytes(b'@echo off\r\ncd /d "%~dp0"\r\njava -jar JuegosSwing.jar\r\n')
        else:
            inicio = carpeta / "iniciar.sh"
            # En Linux, dirname saca la carpeta del script y exec deja Java a cargo del proceso.
            inicio.write_text('#!/bin/sh\ncd -- "$(dirname -- "$0")" || exit 1\nexec java -jar JuegosSwing.jar\n',
                              encoding="ascii")
            inicio.chmod(0o755)
        (carpeta / "LEEME.txt").write_text(
            f"Descomprime la carpeta y ejecuta {inicio.name}.\n"
            "Necesitas Java 8 o posterior. El paquete incluye Node.js para Cripta del Ocaso.\n",
            encoding="utf-8",
        )
        # Creamos el comprimido con su carpeta superior y lo movemos al destino de salida.
        salida.mkdir(parents=True, exist_ok=True)
        formato = "zip" if windows else "gztar"
        generado = shutil.make_archive(str(trabajo / nombre), formato, trabajo, nombre)
        destino = salida / Path(generado).name
        shutil.move(generado, destino)
        return destino


# Solo leemos argumentos si se ejecuta el script directamente.
if __name__ == "__main__":
    argumentos = argparse.ArgumentParser(description=__doc__)
    argumentos.add_argument("plataforma", choices=PUBLICACIONES)
    argumentos.add_argument("--archivo-node", type=Path, help="Archivo oficial ya descargado")
    argumentos.add_argument("--salida", type=Path, default=PROYECTO / "dist")
    opciones = argumentos.parse_args()
    print(construir(opciones.plataforma, opciones.archivo_node, opciones.salida.resolve()))
