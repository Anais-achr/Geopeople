#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
API_DIR="${ROOT_DIR}/api"
DATA_DIR="${API_DIR}/data"

echo "Demarrage de l'API (H2 embarquee)..."
cd "${API_DIR}"

# Arreter une instance deja lancee (sinon H2 : "The file is locked")
if command -v lsof >/dev/null 2>&1 && lsof -i :8080 -sTCP:LISTEN >/dev/null 2>&1; then
  echo "Une instance tourne deja sur le port 8080, arret en cours..."
  pkill -f "GeopeopleApplication" 2>/dev/null || true
  sleep 1
fi

# Verrous H2 orphelins (surtout Linux / apres crash)
rm -f "${DATA_DIR}/geopeople.lock.db" "${DATA_DIR}/geopeople.mv.db.lock.db" 2>/dev/null || true

./gradlew --stop 2>/dev/null || true

# Java 21 sur Mac si disponible (plus stable que Java 25 avec Gradle)
if [ -d "/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home" ]; then
  export JAVA_HOME="/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home"
  export PATH="$JAVA_HOME/bin:$PATH"
fi

./gradlew --no-daemon bootRun
