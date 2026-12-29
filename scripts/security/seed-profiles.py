"""#188. Exercise the packaged backend against disposable PostgreSQL and Redis TLS."""
import os
from pathlib import Path
import runpy
import secrets
import subprocess
import tempfile

fixtures = runpy.run_path(str(Path(__file__).with_name('redis-replicas.py')))
Lab = fixtures['Lab']
check = fixtures['check']
docker = fixtures['docker']
eventually = fixtures['eventually']
request = fixtures['request']


def boot(lab, profile, opt_in, blocked=False):
    env = dict(DB_HOST='pg', DB_PORT='5432', DB_NAME='lab', DB_USER='lab_runtime', DB_PASS=lab.runtime_db,
               DB_MIGRATION_USER='lab', DB_MIGRATION_PASS=lab.db,
               **lab.shared_env, JWT_SECRET=lab.jwt, STRAPI_BASE_URL='http://127.0.0.1:1')
    env.update(lab.transport_env('backend'))
    env.update(REDIS_HOST='redis', REDIS_PASSWORD=lab.password)
    if profile:
        env['SPRING_PROFILES_ACTIVE'] = profile
    if opt_in is not None:
        env['APPLICATION_SEED_ENABLED'] = opt_in
    if profile == 'development' and opt_in == 'true':
        env['APPLICATION_SEED_PASSWORDS_ADMIN'] = secrets.token_hex(20)
    command = ['java', '-Xmx384m', '-Djavax.net.ssl.trustStore=/trust.p12',
               '-Djavax.net.ssl.trustStorePassword=changeit', '-jar', '/app.jar']
    opts = ['--user', f'{os.getuid()}:{os.getgid()}', '-v', f'{lab.jar}:/app.jar:ro',
            '-v', f'{lab.folder}/trust.p12:/trust.p12:ro']
    if blocked:
        command = ['sh', '-c', '"$@" >/tmp/boot 2>&1 || { grep -q DEMO_ACCOUNT_PRESENT /tmp/boot && exit 42; }; exit 1',
                   'sh', *command]
        opts.extend(['--tmpfs', '/tmp:rw,mode=1777'])
    port = lab.run('app', 'maven:3.9-eclipse-temurin-25', env, opts, command, None if blocked else 8080)
    if blocked:
        check(docker('wait', lab.containers['app']) == '42', 'demo guard ' + profile)
        docker('rm', '-v', lab.containers.pop('app'))
        return
    eventually(lambda: request(port, '/actuator/health/readiness')[0] == 200, 'boot ' + str(profile), 75)
    check(request(port, '/actuator/health')[0] == 200, 'health')
    check(request(port, '/actuator/health/liveness')[0] == 200, 'liveness')
    for path in ('/swagger-ui/index.html', '/v3/api-docs'):
        status = request(port, path)[0]
        if profile and 'production' in profile:
            check(status in (401, 403, 404), 'private docs')
        else:
            check(status == 200, 'local docs')
    docker('rm', '-f', '-v', lab.containers['app'])
    del lab.containers['app']


def counts(lab):
    return lab.sql("""select (select count(*) from companies), (select count(*) from users),
        (select count(*) from employees), (select count(*) from user_roles),
        (select count(*) from roles),
        (select count(*) from pg_trigger where tgname='trg_check_operational_capacity')""")


def exercise(lab):
    eventually(lambda: subprocess.run(
        ['docker', 'exec', lab.containers['pg'], 'pg_isready', '-h', '127.0.0.1', '-U', 'lab'],
        capture_output=True, timeout=5).returncode == 0, 'postgres')
    for profile, enabled in [('production', None), ('production', 'true'), ('homolog', 'true'),
                             (None, 'true'), ('development,production', 'true'), ('development', None)]:
        boot(lab, profile, enabled)
        check(counts(lab) == '0|0|0|0|10|1', 'unexpected data ' + str(profile))
        print('PASS no demo', profile, enabled, 'health, docs, roles and trigger')


    # Explicit test fixture only. The application must never provision this privilege.
    lab.sql("""
        insert into roles (id,name) values (gen_random_uuid(),'SYSTEM_ADMIN');
        insert into companies (id,active,name,slug) values (gen_random_uuid(),true,'Fixture','fixture');
        insert into users (id,active,company_id,email,username,password)
        select gen_random_uuid(),true,id,'fixture@example.invalid','fixture',
               crypt(gen_random_uuid()::text,gen_salt('bf',10)) from companies where slug='fixture';
        insert into user_roles (user_id,role_id)
        select u.id,r.id from users u cross join roles r where r.name='SYSTEM_ADMIN';""")
    snapshot = "select id,password,company_id,active from users order by id"
    original = lab.sql(snapshot)
    boot(lab, 'production', 'true')
    check(lab.sql(snapshot) == original, 'existing administrator')
    boot(lab, 'development', 'true')
    check(counts(lab) == '2|7|1|7|11|1', 'local opt-in')
    check(lab.sql("""set role lab_runtime;
        select row_security_active('users'), row_security_active('companies'), count(*) from users;""")
          == 't|t|0', 'runtime must not see users outside tenant scope')
    seeded = lab.sql(snapshot)
    check(original in seeded, 'preserve administrator')
    check(lab.sql("""select c.slug from users u join companies c on c.id=u.company_id
        join user_roles ur on ur.user_id=u.id join roles r on r.id=ur.role_id
        where r.name='SYSTEM_ADMIN'""") == 'fixture', 'global role isolated')
    boot(lab, 'development', 'true')
    check(counts(lab) == '2|7|1|7|11|1' and lab.sql(snapshot) == seeded, 'idempotent')
    print('PASS explicit development, separate administrator, stable identities and hashes')
    for profile in ('production', 'homolog'):
        boot(lab, profile, 'false', blocked=True)
        check(lab.sql(snapshot) == seeded, 'guard must not change data')
        print('PASS existing demo accounts blocked', profile)


if __name__ == '__main__':
    with tempfile.TemporaryDirectory(dir='/dev/shm') as folder:
        lab = Lab(Path(folder), backend_only=True)
        docker('network', 'create', lab.name)
        try:
            lab.start()
            exercise(lab)
        finally:
            lab.close()
