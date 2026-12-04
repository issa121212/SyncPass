#!/usr/bin/env bash
# Actualiza el artefacto conservando el esquema V6 y comprobando los datos.
set -euo pipefail
umask 077
[[ "$EUID" -eq 0 && "$#" -eq 4 ]] || exit 1
candidate=$(realpath -- "$1"); expected="$2"; helper=$(realpath -- "$3"); revision="$4"
[[ "$expected" =~ ^[a-f0-9]{64}$ && "$revision" =~ ^[a-f0-9]{40}$ ]]
[[ "$(sha256sum "$candidate" | cut -d ' ' -f 1)" == "$expected" ]]
version() { runuser -u postgres -- psql -X -v ON_ERROR_STOP=1 -d syncpass -At -c 'SELECT version FROM flyway_schema_history WHERE success ORDER BY installed_rank DESC LIMIT 1'; }
[[ "$(version)" == 6 ]]
systemctl is-active --quiet syncpass
systemctl is-active --quiet nginx
backup=''; paused=false; swapped=false
healthy() {
  for attempt in $(seq 1 60); do
    if curl -fsS --connect-timeout 2 --max-time 3 http://127.0.0.1:8080/actuator/health >/dev/null 2>&1; then return 0; fi
    sleep 2
  done
  return 1
}
recover() {
  result=$?; trap - ERR; set +e
  if [[ "$swapped" == true && -f "$backup/backend.jar" ]]; then
    systemctl stop syncpass
    install -o root -g root -m 0644 "$backup/backend.jar" /opt/syncpass/backend.jar
    install -o root -g root -m 0600 "$backup/backend.env" /etc/syncpass/backend.env
  fi
  if [[ "$paused" == true ]]; then systemctl start syncpass; healthy; systemctl start nginx; fi
  echo "Despliegue interrumpido; respaldo privado: $backup" >&2
  exit "$result"
}
trap recover ERR
snapshot() {
  runuser -u postgres -- psql -X -v ON_ERROR_STOP=1 -d syncpass -At <<'SQL'
SELECT format('SELECT %L, count(*), md5(COALESCE(string_agg(row_data, '''' ORDER BY row_data), '''')) FROM (SELECT to_jsonb(t)::text AS row_data FROM %I t) rows;', tablename, tablename)
FROM pg_tables WHERE schemaname='public' ORDER BY tablename;
\gexec
SQL
}
systemctl stop nginx
paused=true
systemctl stop syncpass
output=$(bash "$helper"); printf '%s\n' "$output"
backup=$(printf '%s\n' "$output" | sed -n 's/^Respaldo completado en directorio privado: //p')
[[ "$backup" == /var/backups/syncpass/pre-migrations-* && -s "$backup/database.dump" ]]
snapshot > "$backup/data-before.txt"
swapped=true
python3 - <<'PY'
from pathlib import Path
p=Path('/etc/syncpass/backend.env');lines=p.read_text().splitlines()
values=dict(line.split('=',1) for line in lines if '=' in line and not line.startswith('#'))
web='4pp1hrlitnamn0pl2es7e8ejmn'
assert values.get('ATTENDANCE_GEO_MODE')=='ENFORCE'
assert web!=values.get('AWS_COGNITO_CLIENT_ID')
assert web in values.get('AWS_COGNITO_ALLOWED_CLIENT_IDS','').split(',')
updates={'OPENAPI_PUBLIC':'true','ATTENDANCE_WEB_CLIENT_IDS':web}
p.write_text('\n'.join(line for line in lines if line.split('=',1)[0] not in updates)+'\n'+''.join(k+'='+v+'\n' for k,v in updates.items()))
PY
install -o root -g root -m 0644 "$candidate" /opt/syncpass/backend.jar.next
mv /opt/syncpass/backend.jar.next /opt/syncpass/backend.jar
systemctl start syncpass
healthy
[[ "$(version)" == 6 ]]
snapshot > "$backup/data-after.txt"
diff -u "$backup/data-before.txt" "$backup/data-after.txt"
curl -fsS http://127.0.0.1:8080/v3/api-docs > "$backup/openapi-after.json"
python3 - "$backup/openapi-after.json" <<'PY'
import json,sys
x=json.load(open(sys.argv[1]));assert x['openapi'].startswith('3.');assert '/api/eventos' in x['paths'];print('OpenAPI verificado:',len(x['paths']),'rutas')
PY
[[ "$(curl -s -o /dev/null -w '%{http_code}' http://127.0.0.1:8080/swagger-ui/index.html)" == 200 ]]
[[ "$(sha256sum /opt/syncpass/backend.jar | cut -d ' ' -f 1)" == "$expected" ]]
printf '{"source_revision":"%s","jar_sha256":"%s","schema":"6","backup":"%s"}\n' "$revision" "$expected" "$backup" > /opt/syncpass/deployment-final.json
chmod 0644 /opt/syncpass/deployment-final.json
systemctl start nginx
paused=false
trap - ERR
echo "Actualización completada; datos idénticos antes/después. Respaldo: $backup"
