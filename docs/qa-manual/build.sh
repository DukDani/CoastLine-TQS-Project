#!/usr/bin/env bash
# Builds the QA Manual PDF from qa-manual.md (needs pandoc and xelatex).
set -euo pipefail
cd "$(dirname "$0")"
pandoc qa-manual.md -o "../CoastLine- QA Manual (Iteration2) - G35.pdf" \
  --pdf-engine=xelatex -H header.tex \
  -V mainfont="Liberation Serif" -V sansfont="Liberation Sans" -V monofont="DejaVu Sans Mono"
