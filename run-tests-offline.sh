#!/bin/sh
# Executes the same scenarios as the JUnit suite without downloading dependencies.
set -eu
cd "$(dirname "$0")"
mkdir -p target/offline-classes
find src/main/java -name '*.java' > target/offline-sources.txt
printf '%s\n' src/test/java/com/assessment/RegistrationScenarios.java >> target/offline-sources.txt
javac --release 17 -Xlint:all -d target/offline-classes @target/offline-sources.txt
java -cp target/offline-classes com.assessment.RegistrationScenarios
