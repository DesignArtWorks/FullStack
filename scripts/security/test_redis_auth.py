"""Exercise the lab's Docker boundary without contacting a daemon."""
import os
from pathlib import Path
import subprocess
import tempfile
import unittest


class RedisLabTest(unittest.TestCase):
    def test_docker_connection_survives_without_application_environment(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            docker = root / "docker"
            docker.write_text("""#!/bin/sh
set -eu
test "$DOCKER_HOST" = unix:///fixture.sock
test "$DOCKER_CONFIG" = "/fixture path"
test "$DOCKER_TLS_VERIFY" = 1
test "$DOCKER_CERT_PATH" = /fixture
test "$SSH_AUTH_SOCK" = /fixture/ssh
test -z "${REDIS_PASSWORD+x}${COMPOSE_FILE+x}"
echo "$1" >> "$HOME/calls"
case "$1" in
  compose)
    if ! grep -q '^REDIS_PASSWORD=' "$5"; then
      echo REDIS_PASSWORD >&2
      exit 1
    fi ;;
  exec)
    if [ "$3" = redis-cli ]; then echo NOAUTH; else echo PONG; fi ;;
esac
""")
            docker.chmod(0o700)
            env = dict(PATH=directory + os.pathsep + os.environ["PATH"], HOME=directory,
                       DOCKER_HOST="unix:///fixture.sock", DOCKER_CONFIG="/fixture path",
                       DOCKER_TLS_VERIFY="1", DOCKER_CERT_PATH="/fixture",
                       SSH_AUTH_SOCK="/fixture/ssh", REDIS_PASSWORD="fixture", COMPOSE_FILE="fixture")
            subprocess.run(["sh", Path(__file__).with_name("test-redis-auth.sh")],
                           env=env, check=True, capture_output=True)
            calls = (root / "calls").read_text().splitlines()
            self.assertEqual(calls.count("network"), 2)
            self.assertEqual(calls.count("exec"), 4)
            self.assertEqual(calls.count("compose"), 5)
