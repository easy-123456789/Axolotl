#!/bin/sh
# Build Axolotl with the JDK only and install the CLI launcher.
set -eu

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
command -v javac >/dev/null 2>&1 || {
  echo "A Java 17 JDK is required (javac was not found). Maven is not required." >&2
  exit 1
}
command -v jar >/dev/null 2>&1 || {
  echo "The Java 17 JDK jar tool was not found." >&2
  exit 1
}

VERSION=1.0.0
BUILD_DIR="$ROOT/target/installer-build"
CLASSES_DIR="$BUILD_DIR/classes"
JAR="$ROOT/target/axolotl-api-$VERSION.jar"
rm -rf "$BUILD_DIR"
mkdir -p "$CLASSES_DIR" "$ROOT/target"
find "$ROOT/src/main/java" -type f -name '*.java' -print > "$BUILD_DIR/sources.list"
[ -s "$BUILD_DIR/sources.list" ] || { echo "No Java sources found." >&2; exit 1; }
javac --release 17 -encoding UTF-8 -d "$CLASSES_DIR" @"$BUILD_DIR/sources.list"
jar --create --file "$JAR" --main-class org.axolotl.cli.Axolotl -C "$CLASSES_DIR" .

APP_DIR="${XDG_DATA_HOME:-$HOME/.local/share}/axolotl"
BIN_DIR="${XDG_BIN_HOME:-$HOME/.local/bin}"
mkdir -p "$APP_DIR" "$BIN_DIR"
cp "$JAR" "$APP_DIR/axolotl.jar"
cat > "$BIN_DIR/axolotl" <<EOF
#!/bin/sh
exec java -jar "$APP_DIR/axolotl.jar" "\$@"
EOF
chmod +x "$BIN_DIR/axolotl"
echo "Installed axolotl to $BIN_DIR/axolotl"
case ":${PATH}:" in
  *":$BIN_DIR:"*) ;;
  *) echo "Add $BIN_DIR to your PATH to use the command in new terminals." ;;
esac
