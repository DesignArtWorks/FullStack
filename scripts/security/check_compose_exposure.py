#!/usr/bin/env python3
"""Guard the production Compose perimeter (#109, ADR-007).

Exit 0 = policy respected, 1 = exposure violation, 2 = execution error.
Renders `docker compose config` with CI-only placeholders, so no real value
is read or printed.
"""
import json
import os
import re
import subprocess
import sys

LOOPBACK = {"127.0.0.1", "::1"}
# Only the frontend may be published beyond loopback (behind the reverse proxy/ALB).
PUBLIC_ALLOWED = {"frontend"}
# Internal services: published only on loopback, for local administration.
LOOPBACK_ONLY = {"backend", "strapi"}
REQUIRED_VAR = re.compile(r"\$\{([A-Z0-9_]+):\?")


def evaluate(config):
    violations = []
    for name, service in sorted(config.get("services", {}).items()):
        if service.get("network_mode") == "host":
            # Host networking exposes every listener; `ports` is ignored.
            violations.append(f"{name}: network_mode host")
            continue
        for port in service.get("ports") or []:
            host_ip = port.get("host_ip") or "0.0.0.0"
            label = f"{name}: {host_ip}:{port.get('published')}->{port.get('target')}"
            if name in PUBLIC_ALLOWED:
                continue
            if name in LOOPBACK_ONLY and host_ip in LOOPBACK:
                continue
            violations.append(label)
    return violations


def render(compose_file):
    with open(compose_file, encoding="utf-8") as handle:
        names = sorted(set(REQUIRED_VAR.findall(handle.read())))
    env = {key: value for key, value in os.environ.items() if key in {"PATH", "HOME", "DOCKER_HOST"}}
    # Compose otherwise loads .env even with a filtered process environment.
    env["COMPOSE_DISABLE_ENV_FILE"] = "1"
    env.update({name: f"ci-only-{name.lower().replace('_', '-')}" for name in names})
    result = subprocess.run(
        # Render every profile so an inactive service cannot hide an exposure.
        ["docker", "compose", "-f", compose_file, "--profile", "*", "config", "--format", "json"],
        env=env, capture_output=True, text=True, check=False,
    )
    if result.returncode != 0:
        raise RuntimeError("docker compose config failed")
    return json.loads(result.stdout)


def main(argv):
    compose_file = argv[1] if len(argv) > 1 else "docker-compose.prod.yml"
    try:
        violations = evaluate(render(compose_file))
    except (OSError, RuntimeError, ValueError) as error:
        print(f"ERROR: cannot evaluate {compose_file}: {error}", file=sys.stderr)
        return 2
    if violations:
        for item in violations:
            print(f"EXPOSED: {item}", file=sys.stderr)
        return 1
    print(f"PASS: {compose_file} publishes internal services only on loopback")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
