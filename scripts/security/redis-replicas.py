"""#173/T004/T005. Run from a clean build. No live databases, tokens or ports are inputs."""
import base64
import json
import os
import secrets
import signal
import socket
import ssl
import subprocess as sp
import tempfile
import time
from concurrent.futures import ThreadPoolExecutor
from contextlib import contextmanager
from http.client import HTTPConnection
from pathlib import Path
from uuid import UUID

import redis_lab_tls as tls
from check_compose_exposure import render

ROOT = Path(__file__).resolve().parents[2]
FRONT = ROOT / 'Frontend/web-app3/escala'
CYCLES = '/api/v1/scheduling/cycles'


def check(ok, stage):
    if not ok:
        raise RuntimeError(stage)


def eventually(predicate, stage, seconds=40):
    end = time.monotonic() + seconds
    while time.monotonic() < end:
        try:
            if predicate():
                return
        except OSError:
            pass
        time.sleep(0.15)
    raise TimeoutError(stage)


def docker(*args, env=None):
    result = sp.run(['docker', *args], capture_output=True, timeout=50,
                    env={**os.environ, **(env or {})})
    check(result.returncode == 0, 'docker ' + args[0])
    return result.stdout.decode().strip()


def request(port, path, body=None, token=None, shared=None):
    client = HTTPConnection('127.0.0.1', port, timeout=18)
    headers = {'Content-Type': 'application/json', 'User-Agent': 'replica-test'}
    if shared:
        headers.update({'X-Escala-Bff-Secret': shared, 'X-Requested-With': 'escala-next-bff'})
    if token:
        headers['Authorization'] = 'Bearer ' + token
    if path.startswith('/api/bff/'):
        headers['Origin'] = f'http://127.0.0.1:{port}'
    try:
        client.request('POST' if body is not None else 'GET', path,
                       json.dumps(body) if body is not None else None, headers)
        response = client.getresponse()
        return response.status, response.read()
    finally:
        client.close()


def post(port, path, body, token=None):
    status, data = request(port, path, body, token)
    check(status == 200, f'{path} HTTP {status}')
    return json.loads(data)


class Lab:
    def __init__(self, folder, *, backend_only=False):
        self.folder = folder
        self.name = 'replicas173-' + secrets.token_hex(6)
        self.containers = {}
        self.production = render(str(ROOT / 'docker-compose.prod.yml'))['services']
        self.frontends = []
        self.password = secrets.token_hex(32)
        # Both clients need the same ephemeral BFF credential. JWT stays on Spring.
        self.shared_env = {'INTERNAL_BFF_SHARED_SECRET': secrets.token_hex(32)}
        self.db = secrets.token_hex(32)
        self.runtime_db = secrets.token_hex(32)
        self.jwt = base64.b64encode(os.urandom(64)).decode()
        self.jar, = (ROOT / 'Backend/java-app1/demo/target').glob('*.jar')
        if backend_only:
            return
        check((FRONT / '.next/BUILD_ID').exists(), 'Build Next.js first')
        check(not any((FRONT / f).exists() for f in
                      ('.env', '.env.local', '.env.production', '.env.production.local')),
              'Use an isolated checkout without frontend env files')

    def run(self, role, image, env, opts, cmd=(), port=None):
        args = ['run', '--pull=never', '-d', '--network', self.name, '--network-alias', role,
                '--log-driver', 'none', '--label', 'lab=' + self.name]
        for key in env:
            args.extend(['-e', key])
        if port:
            args.extend(['-p', f'127.0.0.1::{port}'])
        cid = docker(*args, *opts, image, *cmd, env=env)
        self.containers[role] = cid
        if port:
            return self.port(role, port)

    def port(self, role, port):
        ip, published = docker('port', self.containers[role], str(port)).split(':')
        check(ip == '127.0.0.1', 'loopback only')
        return int(published)

    def start(self):
        # The backend refuses an owner or superuser as its runtime identity (#181).
        role = self.folder / 'runtime-role.sql'
        role.write_text(f"create role lab_runtime login password '{self.runtime_db}';\n")
        role.chmod(0o644)
        self.run('pg', 'postgres:17',
                 dict(POSTGRES_USER='lab', POSTGRES_PASSWORD=self.db, POSTGRES_DB='lab'),
                 ['--tmpfs', '/var/lib/postgresql/data:rw,size=512m',
                  '-v', f'{role}:/docker-entrypoint-initdb.d/runtime-role.sql:ro'])
        tls.prepare(self.folder)
        self.bff = secrets.token_hex(32)
        tls.credentials(self.folder, self.password, self.bff)
        self.run('redis', 'redis:7.4-alpine', {},
                 ['--user', f'{os.getuid()}:{os.getgid()}', '--tmpfs', '/data:rw,mode=1777',
                  '-v', f'{self.folder}:/lab:ro'], ['redis-server', '/lab/redis.conf'], 6379)
        self.psql = ['docker', 'exec', '-i', self.containers['pg'], 'psql', '-XqAt',
                     '-v', 'ON_ERROR_STOP=1', '-U', 'lab', '-d', 'lab']

    def transport_env(self, service):
        env = self.production[service]['environment']
        return {k: v for k, v in env.items() if k.startswith('REDIS_')}

    def spring(self, role):
        env = dict(DB_HOST='pg', DB_PORT='5432', DB_NAME='lab',
                   DB_USER='lab_runtime', DB_PASS=self.runtime_db,
                   DB_MIGRATION_USER='lab', DB_MIGRATION_PASS=self.db,
                   **self.shared_env, JWT_SECRET=self.jwt,
                   APPLICATION_SEED_ENABLED='false', STRAPI_BASE_URL='http://127.0.0.1:1',
                   SPRING_PROFILES_ACTIVE='homolog', SCHEDULE_CYCLE_LOCK_TTL='PT4S',
                   PUBLIC_CONTACT_RATE_LIMIT='6')
        env.update(self.transport_env('backend'))
        env.update(REDIS_HOST='redis', REDIS_PASSWORD=self.password)
        if role == 'production':
            env['SPRING_PROFILES_ACTIVE'] = 'production'
        port = self.run(role, 'maven:3.9-eclipse-temurin-25', env,
                        ['--user', f'{os.getuid()}:{os.getgid()}', '-v', f'{self.jar}:/app.jar:ro',
                         '-v', f'{self.folder}/trust.p12:/trust.p12:ro'],
                        ['java', '-Xmx384m', '-Djavax.net.ssl.trustStore=/trust.p12',
                         '-Djavax.net.ssl.trustStorePassword=changeit', '-jar', '/app.jar'], 8080)
        eventually(lambda: request(port, '/actuator/health/readiness')[0] == 200, role)
        if role == 'production':
            check(request(port, '/v3/api-docs')[0] != 200, 'private OpenAPI')
            return port
        check(request(port, '/swagger-ui/index.html')[0] == 200, 'Swagger')
        check(request(port, '/v3/api-docs')[0] == 200, 'OpenAPI')
        return port

    def frontend(self, backend):
        with socket.socket() as sock:
            sock.bind(('127.0.0.1', 0))
            port = sock.getsockname()[1]
        redis_port = self.port('redis', 6379)
        env = dict(PATH=os.environ['PATH'], HOME=str(self.folder), NODE_ENV='production',
                   NEXT_TELEMETRY_DISABLED='1', NEXTAUTH_SECRET=secrets.token_hex(32),
                   NEXTAUTH_URL=f'http://127.0.0.1:{port}', API_BASE_URL=f'http://127.0.0.1:{backend}',
                   **self.shared_env, STRAPI_API_URL='http://127.0.0.1:1',
                   NODE_EXTRA_CA_CERTS=str(self.folder / 'trusted.crt'),
                   REDIS_URL=f'rediss://bff:{self.bff}@127.0.0.1:{redis_port}')
        if self.frontends:
            env.update(self.transport_env('frontend'))
            env.update(REDIS_HOST='127.0.0.1', REDIS_PORT=str(redis_port), REDIS_PASSWORD=self.bff)
        proc = sp.Popen(['node', 'node_modules/next/dist/bin/next', 'start', '-H', '127.0.0.1',
                         '-p', str(port)], cwd=FRONT, env=env, start_new_session=True,
                        stdout=sp.DEVNULL, stderr=sp.DEVNULL)
        self.frontends.append(proc)
        eventually(lambda: request(port, '/api/auth/session')[0] == 200, 'Next')
        return port

    def redis(self, *args):
        return docker('exec', self.containers['redis'], 'sh', '-c',
                      'export REDISCLI_AUTH="$(cat /lab/pass)"; exec redis-cli --tls --cacert /lab/trusted.crt --user probe --raw "$@"', 'sh', *args)

    def sql(self, statement):
        result = sp.run(self.psql, input=statement, text=True, capture_output=True, timeout=8)
        check(result.returncode == 0, 'fixture SQL')
        return result.stdout.strip()

    @contextmanager
    def hold_row(self, cycle):
        # Stall the first UPDATE deterministically without hooks in production code.
        with sp.Popen(self.psql, stdin=sp.PIPE, stdout=sp.PIPE, stderr=sp.DEVNULL, text=True) as db:
            db.stdin.write(f"begin; select 1 from schedule_cycles where public_id='{cycle}' for update;\n")
            db.stdin.flush()
            try:
                check(db.stdout.readline().strip() == '1', 'row fixture')
                yield
            finally:
                db.communicate('rollback;\n', timeout=8)

    def close(self):
        for proc in self.frontends:
            if proc.poll() is None:
                os.killpg(proc.pid, signal.SIGTERM)
                proc.wait(timeout=10)
        for cid in reversed(list(self.containers.values())):
            docker('rm', '-f', '-v', cid)
        docker('network', 'rm', self.name)


def fixture(lab, port, tenant):
    user = post(port, '/api/v1/auth/register',
                dict(companyName='Lab ' + tenant, username='owner-' + tenant,
                     email=tenant + '@example.invalid', password=secrets.token_hex(16) + 'Az!1'))
    token = user['token']
    cycle = UUID(post(port, CYCLES, dict(year=2026, month=7, timezone='America/Sao_Paulo'), token)['id'])
    lab.sql(f"""
        with staff as (
            insert into employees(id, public_id, active, company_id, email, full_name)
            select gen_random_uuid(), gen_random_uuid(), true, company_id, 'staff@example.invalid', 'Fixture'
            from schedule_cycles where public_id='{cycle}' returning id, company_id
        )
        insert into schedule_cycle_assignments
        (id, public_id, assignment_date, planned_minutes, version, company_id, cycle_id,
         employee_id, legend_code, legend_impact, legend_label, modality)
        select gen_random_uuid(), gen_random_uuid(), '2026-07-06', 480, 0, staff.company_id, c.id,
               staff.id, 'TRAB', 'WORKED', 'Trabalho', 'PRESENCIAL'
        from staff join schedule_cycles c using(company_id) where c.public_id='{cycle}';
    """)
    return token, cycle


def counters(lab, ports):
    # Avoid splitting a batch across two fixed windows.
    if time.time() % 900 > 885:
        time.sleep(16)
    body = dict(name='Test', email='fixture@example.invalid', subject='fixture', message='test')
    with ThreadPoolExecutor(max_workers=4) as pool:
        statuses = list(pool.map(lambda p: request(p, '/api/bff/contact', body)[0], ports * 6))
    check(statuses.count(200) == 6 and statuses.count(429) == 6, 'shared HTTP limits')
    for group, expected in [('bff', 12), ('public', 10)]:
        keys = lab.redis('--scan', '--pattern', 'escala:' + group + ':*').splitlines()
        check(len(keys) == 1, 'shared bucket ' + group)
        check(int(lab.redis('GET', keys[0])) == expected, 'count ' + group)
        check(int(lab.redis('TTL', keys[0])) > 0, 'TTL ' + group)
    print('PASS shared counters and TTL, BFF 12, Spring 10, HTTP 200 x6 and 429 x6')


def transport(lab, backend):
    body = dict(name='Test', email='transport@example.invalid', subject='transport', message='test')
    health = '/actuator/health/readiness'
    config = lab.folder / 'redis.conf'
    original = config.read_text()

    def certificate(name):
        config.write_text(original.replace('/lab/valid.crt', f'/lab/{name}.crt'))
        docker('restart', '-t', '2', lab.containers['redis'])
        port = lab.port('redis', 6379)
        # Pin the exact lab leaf to prove we reached the intended running fixture.
        leaf = (lab.folder / (name + '.crt')).read_text()
        eventually(lambda: ssl.get_server_certificate(('127.0.0.1', port), timeout=2) == leaf, name)
        return lab.frontend(backend)

    def verify(front, expected):
        eventually(lambda: request(backend, health)[0] == expected, 'Redis readiness')
        check(request(backend, '/actuator/health/liveness')[0] == 200, 'independent liveness')
        check(request(backend, '/api/v1/public/contact', body, shared=lab.shared_env['INTERNAL_BFF_SHARED_SECRET'])[0] == expected,
              'Spring transport')
        check(request(front, '/api/bff/contact', body)[0] == expected, 'BFF transport')
        # Exercise the BFF counter alone so a failure downstream cannot hide acceptance.
        env = dict(PATH=os.environ['PATH'], NODE_ENV='production', REDIS_TLS='true',
                   REDIS_HOST='127.0.0.1', REDIS_PORT=str(lab.port('redis', 6379)),
                   REDIS_USERNAME='bff', REDIS_PASSWORD=lab.bff,
                   NODE_EXTRA_CA_CERTS=str(lab.folder / 'trusted.crt'))
        result = sp.run(['node', '--input-type=module', '-e',
                         "import { incrementRedisBucket as inc } from './src/lib/bff/redis-counter.ts';"
                         "console.log(await inc('escala:bff:probe', 60000) === null ? 'blocked' : 'ok')"],
                        cwd=FRONT, env=env, capture_output=True, text=True, timeout=5, check=True)
        check(result.stdout.strip() == ('ok' if expected == 200 else 'blocked'), 'isolated BFF')

    for name in ('unknown', 'mismatch'):
        verify(certificate(name), 503)
        print('PASS rejected TLS', name, 'in both clients')
    front = certificate('valid')
    verify(front, 200)
    check(lab.redis('ACL', 'DRYRUN', 'spring', 'GET', 'escala:bff:probe') != 'OK', 'Spring scope')
    check(lab.redis('ACL', 'DRYRUN', 'bff', 'INCR', 'escala:public:probe') != 'OK', 'BFF scope')
    spring, bff = secrets.token_hex(32), secrets.token_hex(32)
    tls.credentials(lab.folder, spring, bff)
    check(lab.redis('ACL', 'LOAD') == 'OK', 'renew credentials')
    for account in ('spring', 'bff'):
        lab.redis('CLIENT', 'KILL', 'USER', account)
    verify(front, 503)
    lab.password, lab.bff = spring, bff
    docker('stop', '-t', '2', lab.containers['second'])
    backend = lab.spring('renewed')
    verify(lab.frontend(backend), 200)
    print('PASS ACL isolation, revoked credentials, 503 and renewed credentials')
    docker('stop', '-t', '2', lab.containers['renewed'])
    production = lab.spring('production')
    live_front = lab.frontend(production)
    # No reCAPTCHA token. Production must reject the contact after counting it.
    if time.time() % 900 > 890:
        time.sleep(11)
    body['subject'] = 'production-check'
    results = [request(live_front, '/api/bff/contact', body)[0] for _ in range(7)]
    check(results == [400] * 6 + [429], f'production contact statuses {results}')
    for namespace in ('bff', 'public'):
        keys = lab.redis('--scan', '--pattern', 'escala:' + namespace + ':*').splitlines()
        check(any(lab.redis('GET', key) == '7' and int(lab.redis('TTL', key)) > 0
                  for key in keys), 'production counter ' + namespace)
    print('PASS production TLS counters, TTL, tokenless contacts rejected and HTTP 429')


def exercise(lab):
    a, b = lab.spring('first'), lab.spring('second')
    fronts = [lab.frontend(a), lab.frontend(b)]
    counters(lab, fronts)
    owner, cycle = fixture(lab, a, 'alpha')
    other, independent = fixture(lab, b, 'beta')

    def mutate(port, action, token=owner, target=cycle):
        return request(port, f'{CYCLES}/{target}/{action}', {}, token)[0]

    def state():
        return lab.sql(f"select status,business_version,version from schedule_cycles where public_id='{cycle}'")

    def pending():
        return lab.sql("select count(*) from pg_stat_activity where wait_event_type='Lock' "
                       "and query ilike '%update%schedule_cycles%'") == '1'

    check(mutate(b, 'publish', other) in (400, 403, 404), 'tenant isolation')
    with ThreadPoolExecutor(max_workers=1) as pool:
        with lab.hold_row(cycle):
            result = pool.submit(mutate, a, 'publish')
            eventually(pending, 'pending publish', 8)
            key, = lab.redis('--scan', '--pattern', 'escala:schedule-cycle:*').splitlines()
            check(int(lab.redis('PTTL', key)) > 0, 'lease')
            check(mutate(b, 'publish') == 409, 'simultaneous publish')
            check(mutate(b, 'archive') == 409, 'different action')
            check(mutate(b, 'publish', other, independent) == 200, 'independent tenant')
            eventually(lambda: lab.redis('EXISTS', key) == '0', 'TTL expired', 7)
            check(not result.done() and mutate(b, 'publish') == 409, 'expired lease')
        check(result.result() == 200 and state() == 'PUBLICADO|1|1', 'single publication')
        check(mutate(b, 'publish') == 200 and state() == 'PUBLICADO|1|1', 'replay after commit')
        print('PASS tenant isolation, concurrent publication, expiry, replay, one write')
        with lab.hold_row(cycle):
            result = pool.submit(mutate, a, 'rectify')
            eventually(pending, 'pending rectification', 8)
            docker('kill', lab.containers['first'])
            try:
                result.result()
            except OSError:
                pass
            else:
                raise RuntimeError('expected interrupted request')
            check(state() == 'PUBLICADO|1|1', 'rollback')
            check(mutate(b, 'rectify') == 409, 'orphan lock')
        eventually(lambda: lab.redis('EXISTS', key) == '0', 'orphan cleanup', 7)
        check(mutate(b, 'rectify') == 200 and state() == 'RETIFICADO|2|2', 'recovery')
        print('PASS owner terminated, rollback, orphan TTL, takeover and one rectification')

    docker('stop', '-t', '2', lab.containers['redis'])
    eventually(lambda: request(b, '/actuator/health/readiness')[0] == 503, 'readiness')
    check(mutate(b, 'archive') == 503 and state() == 'RETIFICADO|2|2', 'no write offline')
    docker('start', lab.containers['redis'])
    eventually(lambda: request(b, '/actuator/health/readiness')[0] == 200, 'reconnect')
    check(mutate(b, 'archive') == 200 and state() == 'ARQUIVADO|2|3', 'archive after recovery')
    print('PASS Redis downtime, no write, reconnect and archive')
    transport(lab, b)


if __name__ == '__main__':
    with tempfile.TemporaryDirectory(dir='/dev/shm') as tmp:
        lab = Lab(Path(tmp))
        docker('network', 'create', lab.name)
        try:
            lab.start()
            exercise(lab)
        finally:
            lab.close()
