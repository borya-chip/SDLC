#!/usr/bin/env bash
# Пересобрать все диаграммы: PNG (uml/img – для SDD и GitHub) и векторные PDF (uml/pdf – для печати).
# Нужны Java 17+ и Maven (или переменная MVN с путём к mvn); для PDF – Google Chrome или Chromium.
# Поведение (ЛР5) – раскладка smetana; структура (ЛР6) – раскладка Graphviz (ADR-0007): нужна программа dot.
set -euo pipefail
cd "$(dirname "$0")"
VER=1.2024.8
JAR="$HOME/.m2/repository/net/sourceforge/plantuml/plantuml/$VER/plantuml-$VER.jar"
MVN="${MVN:-mvn}"
[ -f "$JAR" ] || "$MVN" -q dependency:get -Dartifact=net.sourceforge.plantuml:plantuml:$VER
if [ -z "${GRAPHVIZ_DOT:-}" ]; then
  GRAPHVIZ_DOT=$(command -v dot || true)
  [ -n "$GRAPHVIZ_DOT" ] || { echo "Graphviz не найден: brew install graphviz или apt install graphviz"; exit 1; }
  export GRAPHVIZ_DOT
fi
java -Djava.awt.headless=true -jar "$JAR" -charset UTF-8 -tpng -o ../img src/[a-z]*.puml

CHROME=""
for c in "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome" google-chrome chromium chromium-browser; do
  if [ -x "$c" ] || command -v "$c" >/dev/null 2>&1; then CHROME="$c"; break; fi
done
if [ -z "$CHROME" ]; then echo "Chrome не найден – PDF не обновлены"; exit 0; fi
TMP=$(mktemp -d)
java -Djava.awt.headless=true -jar "$JAR" -charset UTF-8 -Sdpi=96 -tsvg -o "$TMP" src/[a-z]*.puml
mkdir -p pdf
for svg in "$TMP"/*.svg; do
  name=$(basename "$svg" .svg)
  w=$(grep -o 'width="[0-9.]*px"' "$svg" | head -1 | grep -o '[0-9.]*')
  h=$(grep -o 'height="[0-9.]*px"' "$svg" | head -1 | grep -o '[0-9.]*')
  printf '<!doctype html><meta charset="utf-8"><style>@page{size:%spx %spx;margin:0}html,body{margin:0}img{display:block}</style><img src="%s">' \
    "$w" "$h" "$name.svg" > "$TMP/$name.html"
  "$CHROME" --headless --disable-gpu --no-pdf-header-footer --print-to-pdf="$PWD/pdf/$name.pdf" "file://$TMP/$name.html" 2>/dev/null
done
rm -rf "$TMP"
echo "PNG: uml/img, PDF: uml/pdf"
