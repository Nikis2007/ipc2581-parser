#!/usr/bin/env bash
set -euo pipefail

if ! command -v java >/dev/null 2>&1; then
  echo "java not found. Install JDK 17+ first." >&2
  exit 1
fi

JAR="target/ipc2581-parser-0.1.0-jar-with-dependencies.jar"

if [ ! -f "$JAR" ]; then
  if ! command -v mvn >/dev/null 2>&1; then
    echo "mvn not found and jar is not built." >&2
    echo "Install Maven or build jar in IDE first." >&2
    exit 1
  fi
  mvn -q -DskipTests package
fi

if [ "$#" -lt 1 ] || [ "$#" -gt 2 ]; then
  echo "Usage: ./run.sh <input.xml or -> [output.json]" >&2
  exit 1
fi

java -jar "$JAR" "$@"
