"""RN-SEC106-003: offline coverage of public template names and rotation metadata."""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
INVENTORY = "scripts/security/rotation-inventory.json"
CMS = "Backend/cms-strapi/.env.example"
COMPOSE = ".env.compose.example"
# Inventory ID -> variable name. These are declarations, never assigned values.
TEMPLATES = {
    "Backend/java-app1/demo/.env.example": {
        "postgres.runtime": "DB_PASS",
        "postgres.backend": "DB_MIGRATION_PASS",
        "redis.password": "REDIS_PASSWORD",
        "backend.jwt": "JWT_SECRET",
        "backend.recaptcha": "RECAPTCHA_SECRET",
        "bff.shared": "INTERNAL_BFF_SHARED_SECRET",
        "backend.stripe": "STRIPE_SECRET_KEY",
        "backend.webhook": "STRIPE_WEBHOOK_SECRET",
    },
    "Frontend/web-app3/escala/.env.example": {
        "bff.nextauth": "NEXTAUTH_SECRET",
        "bff.google": "GOOGLE_CLIENT_SECRET",
        "bff.recaptcha": "RECAPTCHA_SECRET",
        "bff.shared": "INTERNAL_BFF_SHARED_SECRET",
    },
    CMS: {
        "postgres.cms": "DATABASE_PASSWORD",
        "cms.app": "APP_KEYS",
        "cms.api": "API_TOKEN_SALT",
        "cms.admin": "ADMIN_JWT_SECRET",
        "cms.transfer": "TRANSFER_TOKEN_SALT",
        "cms.jwt": "JWT_SECRET",
        "cms.encryption": "ENCRYPTION_KEY",
    },
    "Data/postgres/.env.example": {
        "postgres.admin": "POSTGRES_PASSWORD",
        "postgres.backend": "ESCALA_DB_PASSWORD",
        "postgres.runtime": "ESCALA_DB_APP_PASSWORD",
        "postgres.cms": "STRAPI_DB_PASSWORD",
    },
    COMPOSE: {
        "postgres.admin": "POSTGRES_ADMIN_PASSWORD",
        "postgres.backend": "ESCALA_DB_PASSWORD",
        "postgres.runtime": "ESCALA_DB_APP_PASSWORD",
        "postgres.cms": "STRAPI_DB_PASSWORD",
        "redis.password": "REDIS_PASSWORD",
        "backend.jwt": "BACKEND_JWT_SECRET",
        "bff.shared": "INTERNAL_BFF_SHARED_SECRET",
        "cms.app": "STRAPI_APP_KEYS",
        "cms.api": "STRAPI_API_TOKEN_SALT",
        "cms.admin": "STRAPI_ADMIN_JWT_SECRET",
        "cms.transfer": "STRAPI_TRANSFER_TOKEN_SALT",
        "cms.jwt": "STRAPI_JWT_SECRET",
        "cms.encryption": "STRAPI_ENCRYPTION_KEY",
        "bff.nextauth": "NEXTAUTH_SECRET",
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
    # Resolve checkout aliases once. read_public still rejects links below this root.
    root = root.resolve(strict=True)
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
            if SENSITIVE_NAME.search(name.upper()) and name not in bindings.values():
                if name != "NEXT_PUBLIC_RECAPTCHA_SITE_KEY":
                    raise ValueError
            names.add(name)
        if not names.issuperset(bindings.values()):
            raise ValueError
        required.update(bindings)

    inventory = json.loads(read_public(root, INVENTORY), object_pairs_hook=unique_object)
    if not isinstance(inventory, dict) or inventory.keys() != required:
        raise ValueError
    pending = 0
    for item, state in inventory.items():
        if state == "PENDING":
            pending += 1
        elif not isinstance(state, str):
            raise ValueError
        elif item == "redis.password" and re.fullmatch(r"CONFIGURED:#[1-9][0-9]*", state):
            continue
        elif item == "postgres.runtime" and state == "CONFIGURED:#181":
            continue
        elif not EVIDENCE.fullmatch(state):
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
