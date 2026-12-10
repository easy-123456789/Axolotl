#!/bin/sh
# Build Axolotl, install its API into the local Maven repository, and add the CLI to PATH.
set -eu

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
command -v mvn >/dev/null 2>&1 || {
  echo "Maven is required to install Axolotl (https://maven.apache.org/)." >&2
  exit 1
}

mvn -f "$ROOT/pom.xml" -DskipTests install
VERSION=1.0.0
JAR="$ROOT/target/axolotl-api-$VERSION.jar"
[ -f "$JAR" ] || { echo "Build did not produce $JAR" >&2; exit 1; }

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
