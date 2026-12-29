#!/bin/zsh
# Starts the website on http://localhost:4200. Start the backend first. Stop with Ctrl+C.
cd "$(dirname "$0")" && source ./env.sh && cd frontend || exit 1
export NG_CLI_ANALYTICS=false
[ -d node_modules ] || npm ci
exec npx ng serve
