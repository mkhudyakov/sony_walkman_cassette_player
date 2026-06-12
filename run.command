#!/usr/bin/env bash
# Launch the Walkman. Requires Java 17+ (https://adoptium.net).
cd "$(dirname "$0")"
if ! command -v java >/dev/null 2>&1; then
  echo "Java not found. Install a JDK 17+ from https://adoptium.net then re-run."
  exit 1
fi
exec java -jar Walkman.jar
