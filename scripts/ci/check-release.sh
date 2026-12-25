#!/usr/bin/env bash
# Asked before anything is published: a version number can never be reused, so a
# dead token or a forgotten version bump has to stop the release while every
# registry is still untouched. Nothing here publishes a package, and no secret
# value is ever printed.
#
# Usage: check-release.sh versions|crates|npm|nuget|pypi|maven
# Each token check reads the token from the variable the publish step uses.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
UA="synx-format release check (github.com/APERTURESyndicate/synx-format)"
TMP="$(mktemp -d)"
PROBE_TAG=""   # "package tag" while the npm probe tag exists
cleanup() {
  # why: on EXIT, so a cancelled or failed step does not leave the tag behind.
  [ -z "$PROBE_TAG" ] || npm dist-tag rm $PROBE_TAG >"$TMP/rm" 2>&1 ||
    echo "::warning::could not remove the dist-tag ${PROBE_TAG}: $(grep -m1 'npm error [^c]' "$TMP/rm" || tail -1 "$TMP/rm")"
  rm -rf "$TMP"
}
trap cleanup EXIT

fail() { echo "::error::$*"; exit 1; }
need() { [ -n "${!1:-}" ] || fail "$1 is empty"; }

# HTTP status of a request; 000 when there was no answer. Body lands in $TMP/body.
status() { curl -sS --max-time 60 -A "$UA" -o "$TMP/body" -w '%{http_code}' "$@" || true; }

# The same number everywhere: a manifest left behind makes its publish step find
# the old version on the registry and pass without publishing anything.
versions() {
  cd "$ROOT"
  local want bad=0 file got
  # safety: run by hand on a branch, the release would publish code that was
  # never tagged, under the version the manifests still carry.
  if [ "${GITHUB_ACTIONS:-}" = true ] && [ "${IS_DRY_RUN:-false}" != true ] &&
    [ "${GITHUB_REF_TYPE:-}" != tag ]; then
    fail "publishing runs from a vX.Y.Z tag, not from ${GITHUB_REF_NAME:-this ref}: choose the tag, or a dry run"
  fi
  toml() { sed -n 's/^version *= *"\([^"]*\)".*/\1/p' "$1" | head -1; }
  if [ "${GITHUB_REF_TYPE:-}" = "tag" ]; then
    want="${GITHUB_REF_NAME#v}"
  else
    want="$(toml crates/synx-core/Cargo.toml)"
  fi
  local vs=integrations/visualstudio/synx-visualstudio/SynxLanguageService
  # why: everything a user installs follows the release. The MCP server, the AI
  # adapters and `synx_packages` have versions of their own.
  for file in Cargo.toml crates/synx-core/Cargo.toml crates/synx-format/Cargo.toml \
    crates/synx-cli/Cargo.toml crates/synx-lsp/Cargo.toml bindings/python/Cargo.toml \
    bindings/python/pyproject.toml bindings/c-header/Cargo.toml bindings/node/Cargo.toml \
    bindings/node/package.json bindings/wasm/Cargo.toml bindings/kotlin/build.gradle.kts \
    packages/synx-js/package.json parsers/dart/pubspec.yaml \
    parsers/dotnet/src/Synx.Core/Synx.Core.csproj parsers/java/pom.xml \
    parsers/java/src/main/java/com/aperturesyndicate/synx/Synx.java parsers/go/synx.go \
    parsers/swift/Sources/Synx/Synx.swift parsers/cpp/CMakeLists.txt \
    integrations/godot/synx-gdscript/addons/synx/plugin.cfg \
    integrations/vscode/synx-vscode/package.json "$vs/SynxLanguageService.csproj" \
    "$vs/source.extension.vsixmanifest" tree-sitter-synx/package.json; do
    case "$file" in
      *.toml | *.kts | *.cfg) got="$(toml "$file")" ;;
      *.json) got="$(sed -n 's/^ *"version": *"\([^"]*\)".*/\1/p' "$file" | head -1)" ;;
      *.yaml) got="$(awk '/^version:/{print $2; exit}' "$file")" ;;
      # NuGet drops a fourth component that is zero.
      *.csproj) got="$(sed -n 's/.*<Version>\([^<]*\)<\/Version>.*/\1/p' "$file" | head -1)"; got="${got%.0.0}.0"; got="$(echo "$got" | cut -d. -f1-3)" ;;
      *.xml) got="$(sed -n 's/^    <version>\([^<]*\)<\/version>.*/\1/p' "$file" | head -1)" ;;
      *.java | *.swift | *.go) got="$(sed -n 's/.*\(VERSION\|version\|Version\) *= *"\([0-9.]*\)".*/\2/p' "$file" | head -1)" ;;
      *.txt) got="$(sed -n '/^project(/,/)/s/.*VERSION \([0-9.]*\).*/\1/p' "$file" | head -1)" ;;
      *.vsixmanifest) got="$(sed -n 's/.*<Identity [^>]* Version="\([^"]*\)".*/\1/p' "$file" | head -1)" ;;
    esac
    got="${got%$'\r'}"
    if [ "$got" != "$want" ]; then
      echo "::error file=${file}::version is '${got}', the release is '${want}'"
      bad=1
    fi
  done
  [ "$bad" = 0 ] || exit 1
  echo "every manifest says ${want}"
}

# crates.io gives an API token no "who am I": /api/v1/me answers 403 to every
# token, good ones included. Un-yanking a version that is not yanked is a request
# a token may make and that changes nothing; only its "authentication failed"
# is proof of a dead token, anything else leaves the question open.
crates() {
  need CARGO_REGISTRY_TOKEN
  local code version
  code="$(status https://crates.io/api/v1/crates/synx-core)"
  # max_stable_version never names a yanked version.
  version="$(sed -n 's/.*"max_stable_version":"\([0-9.]*\)".*/\1/p' "$TMP/body" 2>/dev/null || true)"
  if [ "$code" != 200 ] || [ -z "$version" ]; then
    echo "::warning::crates.io token cannot be checked (no published version to ask about, HTTP ${code})"
    return 0
  fi
  # safety: un-yanking is only a no-op on a version that is not yanked.
  if [ "$(status "https://crates.io/api/v1/crates/synx-core/${version}")" != 200 ] ||
    ! grep -q '"yanked":false' "$TMP/body"; then
    echo "::warning::crates.io token cannot be checked (synx-core ${version} is not clearly un-yanked)"
    return 0
  fi
  code="$(status -X PUT -H "Authorization: ${CARGO_REGISTRY_TOKEN}" \
    "https://crates.io/api/v1/crates/synx-core/${version}/unyank")"
  if [ "$code" = 200 ]; then
    echo "crates.io accepted the token"
  elif grep -qi 'authentication failed' "$TMP/body" 2>/dev/null; then
    fail "crates.io rejected the token (HTTP ${code})"
  else
    echo "::warning::crates.io token cannot be checked (HTTP ${code}: $(head -c 200 "$TMP/body" 2>/dev/null))"
  fi
}

npm_token() {
  need NODE_AUTH_TOKEN
  local pkg="@aperturesyndicate/synx-format" who owners version out
  # npm prints warnings on stderr; they are not part of the name.
  who="$(npm whoami 2>"$TMP/who")" || fail "npm rejected the token: $(tail -3 "$TMP/who")"
  echo "authenticated as: ${who}"
  owners="$(npm owner ls "$pkg" 2>&1)" || fail "could not read the owners of ${pkg}: ${owners}"
  echo "$owners" | grep -qi "^${who} " || fail "${who} is not an owner of ${pkg}"
  # whoami is a read and passes with a token that cannot publish (3.7.0 died on
  # EOTP after it). Moving a throwaway tag is the smallest write there is.
  version="$(npm view "$pkg" version)" || fail "could not read the latest version of ${pkg}"
  [ -n "$version" ] || fail "${pkg} has no published version to tag"
  PROBE_TAG="${pkg} ci-auth-probe"
  if out="$(npm dist-tag add "${pkg}@${version}" ci-auth-probe 2>&1)"; then
    echo "npm accepted a write without a one-time password"
  elif echo "$out" | grep -qE 'EOTP|E401|E403'; then
    fail "npm refused a write: $(echo "$out" | grep -E 'EOTP|E401|E403' | head -1)"
  else
    fail "npm write check failed: $(echo "$out" | tail -3)"
  fi
}

# nuget.org has no endpoint that just checks a key. Pushing a version that is
# already there makes it authenticate and then skip the duplicate.
#
# safety: the id comes from the project, not from this script. Asked about
# another package, the probe carries a version ours never had, and the push
# publishes it for good.
nuget() {
  need NUGET_API_KEY
  local project="$ROOT/parsers/dotnet/src/Synx.Core" id code version out
  id="$(sed -n 's/.*<PackageId>\([^<]*\)<\/PackageId>.*/\1/p' "$project/Synx.Core.csproj" | head -1)"
  [ -n "$id" ] || fail "Synx.Core.csproj names no PackageId"
  code="$(status "https://api.nuget.org/v3-flatcontainer/$(echo "$id" | tr '[:upper:]' '[:lower:]')/index.json")"
  version="$(tr -d ' \r\n' <"$TMP/body" 2>/dev/null | sed -n 's/.*"\([^"]*\)"\]}$/\1/p' || true)"
  # Without a version known to exist the push below would publish one.
  [ "$code" = 200 ] && [ -n "$version" ] || fail "no published ${id} version to probe with (HTTP ${code})"
  # safety: the build runs targets of the dependencies; the key is not for them.
  env -u NUGET_API_KEY dotnet pack "$project" -c Release -o "$TMP/probe" \
    -p:Version="$version" -p:PackageVersion="$version" >/dev/null
  # Exactly this one file, so nothing but the known duplicate can be pushed.
  [ -f "$TMP/probe/${id}.${version}.nupkg" ] || fail "the probe is not ${id} ${version}"
  if out="$(dotnet nuget push "$TMP/probe/${id}.${version}.nupkg" --api-key "$NUGET_API_KEY" \
    --source https://api.nuget.org/v3/index.json --skip-duplicate --no-symbols 2>&1)"; then
    echo "nuget.org accepted the key; ${id} ${version} was skipped as a duplicate"
  else
    # Never print the raw output: it can echo the request back.
    fail "nuget.org refused the probe: $(echo "$out" | grep -iE '401|403|forbidden|unauthorized|api key' | head -1)"
  fi
}

# The upload endpoint authenticates before it looks at the payload: a form
# without a file answers 400 to a good token and 403 to a bad one.
pypi() {
  need MATURIN_PYPI_TOKEN
  local code
  code="$(status -u "__token__:${MATURIN_PYPI_TOKEN}" \
    --form-string ':action=file_upload' --form-string 'protocol_version=1' \
    https://upload.pypi.org/legacy/)"
  [ "$code" = 400 ] || fail "PyPI did not accept the token (HTTP ${code})"
  echo "PyPI accepted the token"
}

# Asking for the status of a deployment that does not exist publishes nothing.
maven() {
  need MAVEN_USERNAME
  need MAVEN_PASSWORD
  local code auth
  auth="$(printf '%s:%s' "$MAVEN_USERNAME" "$MAVEN_PASSWORD" | base64 | tr -d '\n')"
  code="$(status -X POST -H "Authorization: Bearer ${auth}" \
    'https://central.sonatype.com/api/v1/publisher/status?id=00000000-0000-0000-0000-000000000000')"
  case "$code" in
    401 | 403) fail "Maven Central rejected the credentials (HTTP ${code})" ;;
    200 | 400 | 404) echo "Maven Central accepted the credentials" ;;
    *) echo "::warning::Maven Central credentials cannot be checked (HTTP ${code})" ;;
  esac
}

case "${1:-}" in
  versions | crates | nuget | pypi | maven) "$1" ;;
  npm) npm_token ;;
  *) echo "usage: check-release.sh versions|crates|npm|nuget|pypi|maven" >&2; exit 2 ;;
esac
