#!/usr/bin/env sh
# Builds ready-to-run packages for Windows x64 and Linux x64 in dist/.
#
# Each package holds the application jar, both launcher scripts, a short README
# and a private Java 21 runtime, so the target machine needs nothing installed.
# The runtime is downloaded once from Adoptium and cached in .tools/runtime-cache.
set -eu

ROOT=$(cd "$(dirname "$0")/.." && pwd)
CACHE="$ROOT/.tools/runtime-cache"
DIST="$ROOT/dist"
JRE_RELEASE=21

mkdir -p "$CACHE" "$DIST"

# --- Pick a JDK for building and unpacking the runtimes ----------------------
BUNDLED_JDK=$(ls -d "$ROOT"/.tools/jdk-* 2>/dev/null | head -1 || true)
if [ -z "${JAVA_HOME:-}" ] && [ -n "$BUNDLED_JDK" ]; then
    JAVA_HOME="$BUNDLED_JDK"
    export JAVA_HOME
    PATH="$JAVA_HOME/bin:$PATH"
    export PATH
fi
if [ -z "${JAVA_HOME:-}" ] || [ ! -x "$JAVA_HOME/bin/java" ]; then
    echo "A JDK is needed to build. Set JAVA_HOME and try again." >&2
    exit 1
fi
JAR_TOOL="$JAVA_HOME/bin/jar"

# The jar tool is a native binary on Windows and does not read MSYS paths such
# as /d/projects/app. cygpath rewrites them; elsewhere the path passes through.
to_native() {
    if command -v cygpath >/dev/null 2>&1; then
        cygpath -w "$1"
    else
        printf '%s\n' "$1"
    fi
}

# --- Build the application ---------------------------------------------------
echo "Building the application..."
# clean, so files deleted from src/ do not linger in target/classes and end
# up inside the jar.
( cd "$ROOT" && sh ./mvnw -B -DskipTests clean package > "$ROOT/.tools/build.log" 2>&1 ) || {
    echo "Build failed. Last lines of .tools/build.log:" >&2
    tail -25 "$ROOT/.tools/build.log" >&2
    exit 1
}

JAR=$(ls "$ROOT"/target/library-management-*.jar 2>/dev/null | head -1)
if [ -z "$JAR" ]; then
    echo "Build finished but no jar was produced." >&2
    exit 1
fi
VERSION=$(basename "$JAR" .jar | sed 's/^library-management-//')
echo "Built $(basename "$JAR")"

# --- Java runtimes -----------------------------------------------------------
download_runtime() {
    os=$1
    archive="$CACHE/jre-${JRE_RELEASE}-${os}-x64"
    if [ ! -s "$archive" ]; then
        echo "Downloading the Java $JRE_RELEASE runtime for $os (around 50 MB)..." >&2
        url="https://api.adoptium.net/v3/binary/latest/${JRE_RELEASE}/ga/${os}/x64/jre/hotspot/normal/eclipse?project=jdk"
        curl -fsSL -o "$archive.part" "$url"
        mv "$archive.part" "$archive"
    fi
    printf '%s\n' "$archive"
}

install_runtime() {
    os=$1
    target=$2
    archive=$(download_runtime "$os")
    staging="$CACHE/unpack-${os}"
    rm -rf "$staging" "$target"
    mkdir -p "$staging"

    # Adoptium hands out a zip for Windows and a tarball for Linux; detect by magic bytes.
    if [ "$(head -c 2 "$archive")" = "PK" ]; then
        unzip -q "$archive" -d "$staging"
    else
        tar -xzf "$archive" -C "$staging"
    fi

    inner=$(find "$staging" -maxdepth 1 -mindepth 1 -type d | head -1)
    if [ -z "$inner" ] || { [ ! -f "$inner/bin/java" ] && [ ! -f "$inner/bin/java.exe" ]; }; then
        echo "The downloaded runtime for $os looks incomplete." >&2
        exit 1
    fi
    mv "$inner" "$target"
    rm -rf "$staging"

    # Extracting a Linux tarball on Windows can drop the executable bit, so it is
    # set again here; tar records the mode when the package is packed.
    if [ -d "$target/bin" ]; then
        chmod +x "$target/bin/"* 2>/dev/null || true
    fi
}

# --- Assemble one package ----------------------------------------------------
# Progress lines go to stderr, so the function prints only the package path.
assemble() {
    platform=$1
    runtime_os=$2
    package="$DIST/wyntrix-library-$VERSION-$platform"

    echo "Assembling $platform..." >&2
    rm -rf "$package"
    mkdir -p "$package/app" "$package/data"
    cp "$JAR" "$package/app/"
    cp "$ROOT/run.sh" "$ROOT/run.cmd" "$package/"
    cp "$ROOT/scripts/README-dist.txt" "$package/README.txt"
    chmod +x "$package/run.sh"
    install_runtime "$runtime_os" "$package/jre"
    printf '%s\n' "$package"
}

archive_zip() {
    source_dir=$1
    output=$2
    if command -v zip >/dev/null 2>&1; then
        ( cd "$(dirname "$source_dir")" && zip -qr "$output" "$(basename "$source_dir")" )
    else
        "$JAR_TOOL" cfM "$(to_native "$output")" -C "$(to_native "$(dirname "$source_dir")")" "$(basename "$source_dir")"
    fi
}

WINDOWS_PKG=$(assemble windows-x64 windows)
LINUX_PKG=$(assemble linux-x64 linux)

echo "Creating archives..." >&2
archive_zip "$WINDOWS_PKG" "$DIST/wyntrix-library-$VERSION-windows-x64.zip"
tar -czf "$DIST/wyntrix-library-$VERSION-linux-x64.tar.gz" -C "$DIST" "$(basename "$LINUX_PKG")"

echo
echo "Done. Packages in dist/:"
ls -lh "$DIST" | sed 's/^/  /'
echo
echo "Unpack a package and start run.cmd (Windows) or ./run.sh (Linux)."
