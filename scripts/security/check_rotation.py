"""RN-SEC106-003: offline coverage of public template names and rotation metadata."""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
INVENTORY = "scripts/security/rotation-inventory.json"
CMS = "Backend/cms-strapi/.env.example"
COMPOSE = ".env.compose.example"
# Multiple declarations may describe one rotation obligation.
TEMPLATES = {
    "Backend/java-app1/demo/.env.example": {
        "DB_PASS": "postgres.backend",
        "REDIS_PASSWORD": "redis.password",
        "JWT_SECRET": "backend.jwt",
        "RECAPTCHA_SECRET": "backend.recaptcha",
        "INTERNAL_BFF_SHARED_SECRET": "bff.shared",
        "STRIPE_SECRET_KEY": "backend.stripe",
        "STRIPE_WEBHOOK_SECRET": "backend.webhook",
    },
    "Frontend/web-app3/escala/.env.example": {
        "NEXTAUTH_SECRET": "bff.nextauth",
        "GOOGLE_CLIENT_SECRET": "bff.google",
        "RECAPTCHA_SECRET": "bff.recaptcha",
        "INTERNAL_BFF_SHARED_SECRET": "bff.shared",
    },
    CMS: {
        "DATABASE_PASSWORD": "postgres.cms",
        "APP_KEYS": "cms.app",
        "API_TOKEN_SALT": "cms.api",
        "ADMIN_JWT_SECRET": "cms.admin",
        "TRANSFER_TOKEN_SALT": "cms.transfer",
        "JWT_SECRET": "cms.jwt",
        "ENCRYPTION_KEY": "cms.encryption",
    },
    "Data/postgres/.env.example": {
        "POSTGRES_PASSWORD": "postgres.admin",
        "ESCALA_DB_PASSWORD": "postgres.backend",
        "STRAPI_DB_PASSWORD": "postgres.cms",
    },
    COMPOSE: {
        "POSTGRES_ADMIN_PASSWORD": "postgres.admin",
        "ESCALA_DB_PASSWORD": "postgres.backend",
        "STRAPI_DB_PASSWORD": "postgres.cms",
        "REDIS_PASSWORD": "redis.password",
        "BACKEND_JWT_SECRET": "backend.jwt",
        "INTERNAL_BFF_SHARED_SECRET": "bff.shared",
        "STRAPI_APP_KEYS": "cms.app",
        "STRAPI_API_TOKEN_SALT": "cms.api",
        "STRAPI_ADMIN_JWT_SECRET": "cms.admin",
        "STRAPI_TRANSFER_TOKEN_SALT": "cms.transfer",
        "STRAPI_JWT_SECRET": "cms.jwt",
        "STRAPI_ENCRYPTION_KEY": "cms.encryption",
        "NEXTAUTH_SECRET": "bff.nextauth",
    },
}
SENSITIVE_NAME = re.compile(r"(?:^|_)(?:PASS|PASSWORD|SECRET|TOKEN|SALT|KEYS?)$")
EVIDENCE = re.compile(r"(?:ROTATED|REVOKED):#[1-9][0-9]*")


def read_public(root, relative):
    path = root / relative
    if path.resolve(strict=True) != path or not path.is_file():
        raise ValueError
    return path.read_text(encoding="utf-8")


def unique_object(pairs):
    record = dict(pairs)
    if len(record) != len(pairs):
        raise ValueError
    return record


def verify(root):
    required = set()
    for template, bindings in TEMPLATES.items():
        names = set()
        for line in read_public(root, template).splitlines():
            if not line.strip() or line.lstrip().startswith("#"):
                continue
            name, separator, _ = line.partition("=")
            name = name.strip()
            if not separator or not re.fullmatch(r"[A-Za-z_][A-Za-z_0-9]*", name) or name in names:
                raise ValueError
            if SENSITIVE_NAME.search(name.upper()) and name not in bindings:
                if name != "NEXT_PUBLIC_RECAPTCHA_SITE_KEY":
                    raise ValueError
            names.add(name)
        if not names.issuperset(bindings):
            raise ValueError
        required.update(bindings.values())

    inventory = json.loads(read_public(root, INVENTORY), object_pairs_hook=unique_object)
    if not isinstance(inventory, dict) or inventory.keys() != required:
        raise ValueError
    pending = 0
    for state in inventory.values():
        if state == "PENDING":
            pending += 1
        elif not isinstance(state, str) or not EVIDENCE.fullmatch(state):
            raise ValueError
    return len(required), pending


def main(args, root=ROOT):
    # Only aggregate metadata leaves the process, even on invalid input.
    report = {"releases_findings": False}
    try:
        if args:
            raise ValueError
        total, pending = verify(root)
    except (OSError, RuntimeError, ValueError):
        report["status"] = "INVALID"
        code = 2
    else:
        report.update(total=total, pending=pending,
                      status="PENDING" if pending else "REFERENCED")
        code = 3 if pending else 0
    print(json.dumps(report, sort_keys=True))
    return code


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
