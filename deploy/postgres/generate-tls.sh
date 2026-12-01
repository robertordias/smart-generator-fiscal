#!/bin/sh
# Executar a partir da raiz do projeto. Não substitui certificados existentes.
set -eu
umask 077
TLS_DIR=secrets/postgres
if [ -e "$TLS_DIR/ca.key" ] || [ -e "$TLS_DIR/server.key" ]; then
  echo 'Já existem chaves PostgreSQL. Faça a rotação de forma planejada; nada foi substituído.' >&2
  exit 1
fi
mkdir -p "$TLS_DIR"
openssl req -x509 -newkey rsa:3072 -nodes -sha256 -days 3650 \
  -keyout "$TLS_DIR/ca.key" -out "$TLS_DIR/ca.crt" -subj '/CN=Fiscal Internal PostgreSQL CA'
openssl req -new -newkey rsa:2048 -nodes -sha256 \
  -keyout "$TLS_DIR/server.key" -out "$TLS_DIR/server.csr" -subj '/CN=postgres'
printf '%s\n' 'subjectAltName=DNS:postgres' 'basicConstraints=CA:FALSE' 'keyUsage=digitalSignature,keyEncipherment' 'extendedKeyUsage=serverAuth' > "$TLS_DIR/server.ext"
openssl x509 -req -in "$TLS_DIR/server.csr" -CA "$TLS_DIR/ca.crt" -CAkey "$TLS_DIR/ca.key" \
  -CAcreateserial -out "$TLS_DIR/server.crt" -days 397 -sha256 -extfile "$TLS_DIR/server.ext"
chmod 755 "$TLS_DIR"
chmod 644 "$TLS_DIR/ca.crt" "$TLS_DIR/server.crt"
echo 'TLS PostgreSQL gerado. Guarde ca.key em local restrito/offline e programe a renovação do certificado de servidor.'
