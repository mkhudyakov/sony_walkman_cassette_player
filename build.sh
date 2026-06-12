#!/usr/bin/env bash
# Rebuild Walkman.jar from source. Requires a JDK 17+ (javac). No internet needed.
set -e
cd "$(dirname "$0")"
echo "Compiling..."
rm -rf out && mkdir -p out
find src -name "*.java" ! -name "Shot.java" > .srcs
javac -cp lib/mp3decoder.jar -d out @.srcs
rm -f .srcs
echo "Assembling Walkman.jar..."
rm -rf stage && mkdir -p stage/META-INF
( cd stage && jar xf ../lib/mp3decoder.jar )
cp -r out/com stage/
printf 'Manifest-Version: 1.0\nMain-Class: com.walkman.WalkmanFrame\n' > stage/META-INF/MANIFEST.MF
( cd stage && jar cfm ../Walkman.jar META-INF/MANIFEST.MF com javazoom org META-INF/services )
rm -rf stage out
echo "Done -> Walkman.jar"
