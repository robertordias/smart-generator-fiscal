#!/bin/sh
set -eu
mkdir -p /run/postgres-tls
cp /run/pg-tls-source/server.crt /run/postgres-tls/server.crt
cp /run/pg-tls-source/server.key /run/postgres-tls/server.key
chown root:postgres /run/postgres-tls/server.key
chmod 640 /run/postgres-tls/server.key
chmod 644 /run/postgres-tls/server.crt
exec docker-entrypoint.sh "$@"
