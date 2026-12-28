#!/bin/sh
# #143 T2. Disposable Redis only. Requires Docker Compose with !override.
set -eu
umask 077
cd "$(dirname "$0")/../.."
tmp=$(mktemp -d)
trap 'rm -f "$tmp/lab.env" "$tmp/lab.yml" "$tmp/error"; rmdir "$tmp"' EXIT
project="lab143-$(openssl rand -hex 8)"
name="$project-redis"
# Keep daemon selection consistent without importing application or Compose overrides.
lab_docker() {
  set -- docker "$@"
  for key in DOCKER_HOST DOCKER_CONTEXT DOCKER_CONFIG DOCKER_TLS DOCKER_TLS_VERIFY \
    DOCKER_CERT_PATH DOCKER_API_VERSION SSH_AUTH_SOCK XDG_RUNTIME_DIR; do
    if value=$(printenv "$key"); then
      set -- "$key=$value" "$@"
    fi
  done
  env -i PATH="$PATH" HOME="$HOME" "$@"
}
compose() {
  lab_docker compose -p "$project" \
    --env-file "$tmp/lab.env" -f docker-compose.yml -f "$tmp/lab.yml" "$@"
}
cleanup() {
  compose rm -sfv redis >/dev/null || echo "Check cleanup of $name" >&2
  lab_docker network rm "$project" >/dev/null || echo "Check network $project" >&2
  rm -f "$tmp/lab.env" "$tmp/lab.yml"
  rmdir "$tmp"
}
cat > "$tmp/lab.yml" <<YAML
services:
  redis:
    container_name: $name
    restart: "no"
    ports: !override ["127.0.0.1::6379"]
    healthcheck:
      interval: 1s
networks:
  escala-network: !override
    external: true
    name: $project
YAML
# Satisfy interpolation without using the developer's .env or starting dependencies.
grep -oE '\$\{[A-Z_]+:\?' docker-compose.yml | cut -d '{' -f2 | cut -d : -f1 |
  sort -u | grep -v '^REDIS_PASSWORD$' | sed 's/$/=fixture/' > "$tmp/lab.env"
if compose config -q 2>"$tmp/error"; then
  echo 'Missing Redis credential accepted' >&2
  exit 1
fi
grep -q REDIS_PASSWORD "$tmp/error"
rm "$tmp/error"
printf 'REDIS_PASSWORD=%s\n' "$(openssl rand -hex 32)" >> "$tmp/lab.env"
compose config -q
lab_docker network create "$project" >/dev/null
trap cleanup EXIT
for round in 1 2; do
  compose up -d --pull never --no-deps --force-recreate --wait --wait-timeout 25 redis
  lab_docker exec "$name" redis-cli ping | grep -q '^NOAUTH'
  lab_docker exec "$name" sh -ec 'REDISCLI_AUTH="$(cat /run/secrets/redis_password)" redis-cli ping' | grep -qx PONG
  echo "PASS $round NOAUTH / authenticated PONG"
done
