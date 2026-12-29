#!/bin/zsh
# Runs every automatic check. Stops at the first failure.
cd "$(dirname "$0")" && source ./env.sh || exit 1
set -e
export NG_CLI_ANALYTICS=false CI=1
echo "Backend: build and tests"
(cd backend && sh ./mvnw -q -B verify)
cd frontend
echo "Frontend: format, tests, build, package check"
npx prettier --check src
npx ng test --watch=false
npx ng build
npm audit
echo "All checks passed."
