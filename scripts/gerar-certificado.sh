#!/bin/sh
# Gera um certificado autoassinado para pedal-de-bairro.test (válido por 365 dias).
# Uso: sh scripts/gerar-certificado.sh   (Git Bash no Windows, Linux ou macOS)
set -eu

# Caminhos relativos à raiz do projeto: funcionam igual no Git Bash e no Linux.
cd "$(dirname "$0")/.."
mkdir -p proxy/certs

# MSYS_NO_PATHCONV evita que o Git Bash transforme "/CN=..." em um caminho do Windows.
MSYS_NO_PATHCONV=1 openssl req -x509 -nodes -newkey rsa:2048 -days 365 \
  -keyout proxy/certs/pedal-de-bairro.test.key \
  -out    proxy/certs/pedal-de-bairro.test.crt \
  -subj   "/CN=pedal-de-bairro.test/O=Pedal de Bairro" \
  -addext "subjectAltName=DNS:pedal-de-bairro.test,DNS:www.pedal-de-bairro.test,DNS:localhost"

# O openssl grava a chave com permissão 600 (só o dono lê). O Nginx do container roda como
# uid 101, outro usuário, então precisa de leitura. Aceitável para um certificado autoassinado
# de demonstração; em produção a chave ficaria em um volume ou secret com dono uid 101.
chmod 644 proxy/certs/pedal-de-bairro.test.key proxy/certs/pedal-de-bairro.test.crt

echo "Certificado criado em proxy/certs/"
