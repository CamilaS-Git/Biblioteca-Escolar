#!/bin/sh
set -eu

SCRIPT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
cd "$SCRIPT_DIR"

if ! command -v javac >/dev/null 2>&1; then
    printf '%s\n' 'ERRO: JDK nao encontrado. Instale o JDK 17 ou superior e disponibilize java e javac no PATH.' >&2
    exit 1
fi

if [ ! -f "lib/h2-2.5.252.jar" ]; then
    printf '%s\n' 'ERRO: Dependencia lib/h2-2.5.252.jar nao encontrada.' >&2
    exit 1
fi

mkdir -p .build
javac -encoding UTF-8 -cp 'lib/h2-2.5.252.jar' -sourcepath src -d .build src/bibliotecaLeMais/Program.java

if [ "${1-}" = '--build-only' ]; then
    printf '%s\n' 'Compilacao concluida. Classes em .build.'
    exit 0
fi

exec java -cp '.build:lib/h2-2.5.252.jar' bibliotecaLeMais.Program "$@"