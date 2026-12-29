#!/bin/zsh
# Starts the API on http://127.0.0.1:8080. Stop with Ctrl+C.
cd "$(dirname "$0")" && source ./env.sh && cd backend && exec sh ./mvnw -q spring-boot:run
