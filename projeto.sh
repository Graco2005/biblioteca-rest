#!/usr/bin/env bash
set -euo pipefail

if [[ $# -ne 1 ]] || [[ ! "$1" =~ ^(servico|tela|compilar)$ ]]; then
    echo "Uso: $0 {servico|tela|compilar}" >&2
    exit 1
fi

acao="$1"
script_dir="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
cd "$script_dir"

# Localiza o JDK 17+ no JAVA_HOME, no PATH ou entre os JDKs instalados em ~/.jdks.
pastas=()
if [[ -n "${JAVA_HOME:-}" ]]; then
    pastas+=("$JAVA_HOME/bin")
fi
if command -v javac >/dev/null 2>&1; then
    pastas+=("$(dirname "$(command -v javac)")")
fi
if [[ -d "$HOME/.jdks" ]]; then
    while IFS= read -r dir; do
        pastas+=("$dir/bin")
    done < <(ls -dt "$HOME/.jdks"/*/ 2>/dev/null || true)
fi

bin=""
for pasta in "${pastas[@]}"; do
    compilador="$pasta/javac"
    if [[ -x "$compilador" && -x "$pasta/jar" && -x "$pasta/java" ]]; then
        versao_saida="$("$compilador" -version 2>&1 || true)"
        if [[ "$versao_saida" =~ javac[[:space:]]+([0-9]+) ]] && (( BASH_REMATCH[1] >= 17 )); then
            bin="$pasta"
            break
        fi
    fi
done

if [[ -z "$bin" ]]; then
    echo "Instale um JDK 17 ou superior e configure JAVA_HOME." >&2
    exit 1
fi

if [[ "$acao" == "compilar" ]]; then
    classes="$(mktemp -d)"
    trap 'rm -rf "$classes"' EXIT
    mkdir -p dist

    mapfile -t fontes < <(find src -type f -name '*.java' | sort)
    "$bin/javac" --release 17 -encoding UTF-8 -cp "lib/gson-2.13.2.jar" -d "$classes" "${fontes[@]}"

    empacotar() {
        local nome="$1"
        local principal="$2"
        shift 2
        local manifesto="$classes/$nome.mf"
        printf 'Manifest-Version: 1.0\nMain-Class: %s\nClass-Path: ../lib/gson-2.13.2.jar\n\n' "$principal" > "$manifesto"

        local entradas=()
        for pacote in "$@"; do
            entradas+=(-C "$classes" "$pacote")
        done
        "$bin/jar" --create --file "dist/$nome.jar" --manifest "$manifesto" "${entradas[@]}"
    }

    empacotar catalogo catalogo.CatalogoApplication catalogo api model/Livro.class
    echo "Compilado. O servico esta em dist/catalogo.jar."
else
    if [[ "$acao" == "servico" ]]; then
        exec "$bin/java" -jar dist/catalogo.jar
    else
        url="http://127.0.0.1:8081/"
        echo "Abrindo interface web em $url"
        if command -v xdg-open >/dev/null 2>&1; then
            xdg-open "$url" >/dev/null 2>&1 || true
        else
            echo "Acesse $url no navegador."
        fi
    fi
fi

