#!/usr/bin/env bash
# Guards the POMs that get published. Run after `mvn package` (flatten runs in process-resources).
# Each check here is a regression that has already shipped once.
set -euo pipefail
cd "$(dirname "$0")/../.."

fail() { echo "::error::$1"; exit 1; }

parent=base-starter-parent/.flattened-pom.xml
[ -f "$parent" ] || fail "$parent missing: flatten did not run"

# Consumers must inherit spring-boot-starter-parent (repackage, compiler setup).
grep -q '<artifactId>spring-boot-starter-parent</artifactId>' "$parent" \
  || fail "published base-starter-parent lost its <parent>: consumers would build thin jars"

# Consumers must not inherit the flatten plugin or publishing extensions.
sed -n '/<artifactId>flatten-maven-plugin<\/artifactId>/,/<\/plugin>/p' "$parent" | grep -q '<inherited>false</inherited>' \
  || fail "flatten-maven-plugin in base-starter-parent must be <inherited>false</inherited>"

# Consumers must not be forced to build an OCI image on every package.
awk '/<profiles>/{p=1} !p' "$parent" | grep -q 'build-image-no-fork' \
  && fail "base-starter-parent binds build-image outside an opt-in profile"

# The parent manages versions only; dependencies it declared would be forced on every app.
sed '/<dependencyManagement>/,/<\/dependencyManagement>/d' "$parent" | grep -q '<dependencies>' \
  && fail "base-starter-parent declares <dependencies>: manage them in <dependencyManagement> instead"

# Maven Central rejects POMs without this metadata (base-starter-parent does not inherit the root).
for f in base-*/.flattened-pom.xml; do
  for e in description url licenses developers scm; do
    grep -q "<$e>" "$f" || fail "$f has no <$e>, which Maven Central requires"
  done
done

# No unresolved CI-friendly version in anything we publish.
for f in .flattened-pom.xml */.flattened-pom.xml; do
  grep -q '\${revision}' "$f" && fail "$f still contains \${revision}"
done

echo "Published POMs OK"
