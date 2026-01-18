
# Start server
cd server
/usr/lib/jvm/java-21-openjdk-amd64/bin/java -jar paper-1.21.11-97.jar

# Find WSL Ip

 ip addr show eth0

# Run automaton tests

javac src/main/java/me/murtato/physicsanomalies/automata/core/*.java
java -ea -cp src/main/java me.murtato.physicsanomalies.automata.core.AutomatonTest

# Build and run proj:
./gradlew build

Then copy build/libs/PhysicsAnomalies.jar into server/plugins/

Then start server:
cd server
/usr/lib/jvm/java-21-openjdk-amd64/bin/java -jar paper-1.21.11-97.jar

Run:
/automata

AUTOMATED:
./run.sh


# Notes

Need java 21
