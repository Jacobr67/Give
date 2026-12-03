#!/bin/sh
# Builds Give for both game builds: give-1.0.0-game1.11.jar and give-1.0.0-game1.11d.jar.
# Needs JDK 17+. UNCLASHED_OLD / UNCLASHED_BETA = the game's jar run through tools/Unclash (see Wildlife build.sh), LOADER_JAR = EdenModLoader.jar 0.9.x.
set -e
cd "$(dirname "$0")"
: "${UNCLASHED_OLD:?}" "${UNCLASHED_BETA:?}" "${LOADER_JAR:?}" "${GAME_OLD:?}" "${GAME_BETA:?}"
ASM="tools/lib/asm-9.7.1.jar:tools/lib/asm-commons-9.7.1.jar:tools/lib/asm-tree-9.7.1.jar"
rm -rf build; mkdir -p build/tools build/old build/beta build/src-beta out
javac --release 17 -encoding UTF-8 -cp "$ASM" -d build/tools tools/Unclash.java tools/CheckRefs.java
# beta source: the game's UI package was re-lettered (i.l -> i.m, i.n -> i.o, i.g -> i.h)
cp -r src/give build/src-beta/
sed -i -e 's/net\.osaris\.alchemist\.i\.l\b/net.osaris.alchemist.i.m/g' -e 's/net\.osaris\.alchemist\.i\.n\b/net.osaris.alchemist.i.o/g' -e 's/net\.osaris\.alchemist\.i\.g\.e/net.osaris.alchemist.i.h.e/g' build/src-beta/give/*.java
for B in old beta; do
  if [ $B = old ]; then SRC=src; CP="$UNCLASHED_OLD"; GAME="$GAME_OLD"; NAME=give-1.0.0-game1.11.jar; else SRC=build/src-beta; CP="$UNCLASHED_BETA"; GAME="$GAME_BETA"; NAME=give-1.0.0-game1.11d.jar; fi
  javac --release 17 -encoding UTF-8 -Xlint:-options -d build/$B -cp "$CP:$LOADER_JAR" $(find $SRC -name '*.java')
  java -cp "build/tools:$ASM" Unclash --back build/$B
  jar --create --file out/$NAME -C build/$B .
  java -cp "build/tools:$ASM" CheckRefs out/$NAME "$GAME" "$LOADER_JAR" > build/checkrefs-$B.log || { cat build/checkrefs-$B.log; exit 1; }
  tail -2 build/checkrefs-$B.log
done
ls -l out
