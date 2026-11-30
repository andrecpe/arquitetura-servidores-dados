#!/bin/sh
# Demonstra a escala horizontal: sobe 3 réplicas do catálogo e mostra o proxy distribuindo as
# requisições entre elas (cabeçalho X-Instancia = nome do container que respondeu).
# Uso: sh scripts/teste-escala.sh [réplicas]
set -eu

REPLICAS="${1:-3}"
HOST="pedal-de-bairro.test"

echo "Escalando o catálogo para $REPLICAS réplicas..."
docker compose up -d --scale catalogo="$REPLICAS" --no-recreate --wait catalogo

# O proxy resolve o DNS do Docker a cada 5 s (resolver valid=5s), sem reiniciar.
sleep 6

echo "Fazendo 30 requisições pelo proxy:"
for _ in $(seq 1 30); do
  curl -s -o /dev/null -D - -H "Host: $HOST" http://127.0.0.1/api/catalogo/servicos | tr -d '\r' | sed -n 's/^[Xx]-[Ii]nstancia: //p'
done | sort | uniq -c | tee /tmp/escala.txt

distintas=$(wc -l < /tmp/escala.txt | tr -d ' ')
echo "Réplicas que responderam: $distintas de $REPLICAS"

if [ "${MANTER:-0}" != "1" ]; then
  echo "Voltando para 1 réplica..."
  docker compose up -d --scale catalogo=1 --no-recreate --wait catalogo
fi

[ "$distintas" -eq "$REPLICAS" ]
