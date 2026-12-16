#!/usr/bin/env bash
# Builds both reports from their Markdown sources, and the diagrams from PlantUML. Needs only Docker.
set -euo pipefail
export MSYS_NO_PATHCONV=1
cd "$(dirname "$0")"
here="$(pwd -W 2>/dev/null || pwd)"

docker run --rm -v "$here/product-spec/diagrams:/data" -w /data plantuml/plantuml:latest -tpng "*.puml"

build() { # folder, source, output
  docker run --rm -v "$here:/docs" -w "/docs/$1" pandoc/extra:latest-ubuntu "$2" -o "../$3" \
    --pdf-engine=xelatex -H ../report-header.tex -H header.tex \
    -V mainfont="SourceSans3" -V mainfontoptions="Extension=.otf" -V mainfontoptions="UprightFont=*-Regular" \
    -V mainfontoptions="BoldFont=*-Bold" -V mainfontoptions="ItalicFont=*-RegularIt" \
    -V mainfontoptions="BoldItalicFont=*-BoldIt" \
    -V monofont="DejaVu Sans Mono" -V monofontoptions="Scale=0.8"
}
build product-spec product-spec.md "CoastLine- Product Specs report (Final) - G35.pdf"
build qa-manual qa-manual.md "CoastLine- QA Manual (Final) - G35.pdf"
