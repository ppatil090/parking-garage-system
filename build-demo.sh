#!/bin/zsh
# Makes a folder that starts the finished application with a double-click. It needs only Java 21.
# Use: ./build-demo.sh <new folder>
[ -n "$1" ] && [ ! -e "$1" ] || { echo "Name a folder that does not exist yet."; exit 1; }
mkdir -p "$1" && out="$(cd "$1" && pwd)" && cd "$(dirname "$0")" && source ./env.sh || exit 1
set -e
export NG_CLI_ANALYTICS=false CI=1
files="$out/demo-files"
classes=$(mktemp -d)
mkdir "$files"
# The code needs Java 21. The project itself is built with 25.
(cd backend && sh ./mvnw -q -B clean verify -Djava.version=21)
cp backend/target/parking-garage-api-*.jar "$files/parking-garage-api.jar"
(cd frontend && { [ -d node_modules ] || npm ci; } && npx ng build)
cp -R frontend/dist/parking-garage-web/browser "$files/website"
cp frontend/dist/parking-garage-web/3rdpartylicenses.txt "$files/website-licences.txt"
javac --release 21 -d "$classes" demo/StartDemo.java
jar --create --file "$files/start-demo.jar" --main-class StartDemo -C "$classes" .
cp demo/Start\ on* "$out/"
echo "Ready: $out"
