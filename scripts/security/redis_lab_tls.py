"""Ephemeral Redis TLS fixtures for #173. Run only via redis-replicas.py."""
import secrets
import subprocess as sp


def credentials(folder, spring, bff):
    (folder / 'users.acl').write_text(
        'user default off\n'
        f'user probe on >{(folder / "pass").read_text()} ~* +@all\n'
        f'user bff on >{bff} ~escala:bff:* +incr +expire\n'
        f'user spring on >{spring} ~escala:public:* ~escala:schedule-cycle:* ~escala:schedule-generate:* '
        '+ping +info +client|setinfo +incr +incrby +expire +pexpire +set +get +del +eval +evalsha\n')


def prepare(folder):
    def run(*args):
        sp.run(args, check=True, capture_output=True, cwd=folder, timeout=20)

    for ca in ('trusted', 'other'):
        run('openssl', 'req', '-x509', '-newkey', 'rsa:2048', '-nodes', '-days', '1',
            '-subj', '/CN=' + ca, '-keyout', ca + '.key', '-out', ca + '.crt',
            '-addext', 'basicConstraints=critical,CA:TRUE')
    run('openssl', 'req', '-newkey', 'rsa:2048', '-nodes', '-subj', '/CN=fixture',
        '-keyout', 'server.key', '-out', 'server.csr')
    for cert, issuer in [('valid', 'trusted'), ('mismatch', 'trusted'), ('unknown', 'other')]:
        names = 'DNS:wrong.invalid' if cert == 'mismatch' else 'DNS:redis,IP:127.0.0.1'
        (folder / 'extensions').write_text('extendedKeyUsage=serverAuth\nsubjectAltName=' + names)
        run('openssl', 'x509', '-req', '-days', '1', '-in', 'server.csr', '-CA', issuer + '.crt',
            '-CAkey', issuer + '.key', '-CAcreateserial', '-extfile', 'extensions', '-out', cert + '.crt')
    run('keytool', '-importcert', '-noprompt', '-file', 'trusted.crt', '-keystore', 'trust.p12',
        '-storepass', 'changeit', '-storetype', 'PKCS12')
    (folder / 'pass').write_text(secrets.token_hex(32))
    (folder / 'redis.conf').write_text(
        'port 0\ntls-port 6379\ntls-auth-clients no\ntls-ca-cert-file /lab/trusted.crt\n'
        'tls-key-file /lab/server.key\ntls-cert-file /lab/valid.crt\ntls-protocols "TLSv1.2 TLSv1.3"\n'
        'aclfile /lab/users.acl\nappendonly no\nsave ""\n')
