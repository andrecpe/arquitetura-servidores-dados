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

echo "Certificado criado em proxy/certs/"
