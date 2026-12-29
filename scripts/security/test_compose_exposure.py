import os
import sys
import unittest
from pathlib import Path
from tempfile import TemporaryDirectory

sys.path.insert(0, os.path.dirname(__file__))
from check_compose_exposure import evaluate, render  # noqa: E402


def port(host_ip, published, target):
    entry = {"published": published, "target": target}
    if host_ip is not None:
        entry["host_ip"] = host_ip
    return entry


class ComposeExposureTest(unittest.TestCase):
    def test_production_redis_requires_external_tls_and_separate_credentials(self):
        compose = Path(__file__).resolve().parents[2] / "docker-compose.prod.yml"
        services = render(str(compose))["services"]
        self.assertNotIn("redis", services)
        for service, user in [("backend", "spring"), ("frontend", "bff")]:
            env = services[service]["environment"]
            self.assertNotIn("redis", services[service].get("depends_on", {}))
            self.assertEqual(env["REDIS_HOST"], "ci-only-redis-host")
            self.assertEqual(env["REDIS_PORT"], "6379")
            self.assertEqual(env["REDIS_TLS"], "true")
            self.assertEqual(env["REDIS_USERNAME"], user)
            self.assertEqual(env["REDIS_PASSWORD"], f"ci-only-redis-{user}-password")
            self.assertFalse(env.get("REDIS_URL"))
            for other, config in services.items():
                if other != service:
                    self.assertNotIn(env["REDIS_PASSWORD"], config.get("environment", {}).values())

    def test_demo_seed_is_off_by_default_and_forced_off_in_production(self):
        root = Path(__file__).resolve().parents[2]
        for name in ("docker-compose.yml", "docker-compose.prod.yml"):
            env = render(str(root / name))["services"]["backend"]["environment"]
            self.assertEqual(env["APPLICATION_SEED_ENABLED"], "false")
        production = (root / "docker-compose.prod.yml").read_text()
        self.assertNotIn("${APPLICATION_SEED_ENABLED", production)

    def test_render_ignores_local_dotenv(self):
        with TemporaryDirectory() as directory:
            project = Path(directory)
            compose = project / "compose.yaml"
            compose.write_text(
                'services:\n  frontend:\n    image: example/frontend\n'
                '    ports: ["${FRONTEND_PORT:-3000}:3000"]\n',
                encoding="utf-8",
            )
            baseline = render(str(compose))
            (project / ".env").write_text("FRONTEND_PORT=3101\n", encoding="utf-8")
            self.assertEqual(render(str(compose)), baseline)

    def test_current_policy_passes(self):
        config = {"services": {
            "postgres": {}, "redis": {"ports": []},
            "backend": {"ports": [port("127.0.0.1", "8080", 8080)]},
            "strapi": {"ports": [port("127.0.0.1", "1337", 1337)]},
            "frontend": {"ports": [port(None, "3000", 3000)]},
        }}
        self.assertEqual(evaluate(config), [])

    def test_backend_on_all_interfaces_fails(self):
        config = {"services": {"backend": {"ports": [port(None, "8080", 8080)]}}}
        self.assertEqual(evaluate(config), ["backend: 0.0.0.0:8080->8080"])

    def test_strapi_on_explicit_public_ip_fails(self):
        config = {"services": {"strapi": {"ports": [port("0.0.0.0", "1337", 1337)]}}}
        self.assertEqual(evaluate(config), ["strapi: 0.0.0.0:1337->1337"])

    def test_database_and_cache_never_published(self):
        config = {"services": {
            "postgres": {"ports": [port("127.0.0.1", "5432", 5432)]},
            "redis": {"ports": [port("127.0.0.1", "6379", 6379)]},
        }}
        self.assertEqual(len(evaluate(config)), 2)

    def test_unknown_service_with_port_fails(self):
        config = {"services": {"adminer": {"ports": [port("127.0.0.1", "8081", 8080)]}}}
        self.assertEqual(evaluate(config), ["adminer: 127.0.0.1:8081->8080"])

    def test_host_network_mode_fails(self):
        config = {"services": {"backend": {"network_mode": "host", "ports": [port("127.0.0.1", "8080", 8080)]}}}
        self.assertEqual(evaluate(config), ["backend: network_mode host"])

    def test_host_network_mode_fails_even_for_frontend(self):
        config = {"services": {"frontend": {"network_mode": "host"}}}
        self.assertEqual(evaluate(config), ["frontend: network_mode host"])

    def test_ipv6_loopback_accepted(self):
        config = {"services": {"backend": {"ports": [port("::1", "8080", 8080)]}}}
        self.assertEqual(evaluate(config), [])


if __name__ == "__main__":
    unittest.main()
