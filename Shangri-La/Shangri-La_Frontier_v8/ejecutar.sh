#!/bin/sh
cd "$(dirname "$0")"
rm -rf out && mkdir -p out
javac -encoding UTF-8 -d out src/*.java || exit 1
cp -r src/sprites out/sprites && cp src/portada.png out/portada.png
if [ -d src/audio ]; then cp -r src/audio out/audio; fi
java -cp out MenuPrincipal
