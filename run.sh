#!/usr/bin/env bash
set -e

echo "=== Building plugin ==="
./gradlew build

echo "=== Removing old plugin jar ==="
rm -f server/plugins/PhysicsAnomalies.jar

echo "=== Copying new plugin jar ==="
cp build/libs/PhysicsAnomalies.jar server/plugins/PhysicsAnomalies.jar

echo "=== Starting Paper server ==="
cd server
/usr/lib/jvm/java-21-openjdk-amd64/bin/java -jar paper-1.21.11-97.jar
