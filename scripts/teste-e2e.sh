#!/bin/sh
# Teste ponta a ponta: fala com a aplicação só pelo proxy, como um navegador faria.
# Os corpos JSON usam só ASCII: o Git Bash no Windows não envia argumentos em UTF-8.
# Uso: sh scripts/teste-e2e.sh [URL_BASE]   (padrão http://127.0.0.1, com Host pedal-de-bairro.test)
set -eu

BASE="${1:-http://127.0.0.1}"
HOST="pedal-de-bairro.test"
PROMETHEUS="${PROMETHEUS:-http://127.0.0.1:9090}"
falhas=0
total=0

req() { curl -sS -H "Host: $HOST" -o /tmp/e2e-corpo -w "%{http_code}" "$@"; }

verifica() { # descrição, status esperado, status obtido, [texto esperado no corpo]
  total=$((total + 1))
  if [ "$3" = "$2" ] && { [ -z "${4:-}" ] || grep -q -- "$4" /tmp/e2e-corpo; }; then
    echo "  ok   $1"
  else
    esperado="$2"
    [ -n "${4:-}" ] && esperado="$2 com \"$4\""
    echo "  FALHA $1 (esperado $esperado, veio $3)"; head -c 300 /tmp/e2e-corpo; echo
    falhas=$((falhas + 1))
  fi
}

echo "Front e proxy"
verifica "página inicial (Angular)"              200 "$(req "$BASE/")" "<app-root>"
verifica "rota do Angular cai no index.html"     200 "$(req "$BASE/acompanhar")" "<app-root>"
verifica "healthcheck do proxy"                  200 "$(req "$BASE/healthz")" "ok"
verifica "rota de API inexistente vira JSON 404" 404 "$(req "$BASE/api/nada")" "nao_encontrado"
total=$((total + 1))
if curl -s -o /dev/null -H "Host: outro.test" "$BASE/"; then
  echo "  FALHA host desconhecido deveria ser recusado"; falhas=$((falhas + 1))
else
  echo "  ok   host desconhecido é recusado (444)"
fi
total=$((total + 1))
if curl -sSI -H "Host: $HOST" "$BASE/" | grep -qi "content-security-policy"; then
  echo "  ok   cabeçalhos de segurança presentes"
else
  echo "  FALHA cabeçalho Content-Security-Policy ausente"; falhas=$((falhas + 1))
fi

echo "Catálogo"
verifica "lista serviços"                        200 "$(req "$BASE/api/catalogo/servicos")" "Revisão completa"

echo "Orçamentos (chama o catálogo pela rede interna)"
verifica "cria orçamento com estimativa"         201 "$(req -X POST -H 'Content-Type: application/json' \
  -d '{"nome":"Teste E2E","contato":"e2e@exemplo.test","bicicleta":"Caloi","descricao":"Teste","servicosIds":[3,5]}' \
  "$BASE/api/orcamentos")" '"valorEstimado":80'
verifica "lista orçamentos"                      200 "$(req "$BASE/api/orcamentos")" "Teste E2E"

echo "Agenda"
DATA=$(date -d "next tuesday" +%F 2>/dev/null || date -v+tue +%F)
verifica "disponibilidade de terça"              200 "$(req "$BASE/api/agenda/disponibilidade?data=$DATA")" '"aberto":true'
verifica "reserva horário"                       201 "$(req -X POST -H 'Content-Type: application/json' \
  -d "{\"data\":\"$DATA\",\"hora\":\"17:00\",\"nome\":\"E2E\",\"telefone\":\"11955550000\",\"servico\":\"Revisao completa\"}" \
  "$BASE/api/agenda/agendamentos")" '"id"'

echo "Ordens de serviço"
verifica "acompanha PB-0001 com final 0101"      200 "$(req "$BASE/api/ordens/acompanhar/PB-0001?final=0101")" "historico"
verifica "não revela ordem com final errado"     404 "$(req "$BASE/api/ordens/acompanhar/PB-0001?final=1234")"

echo "Estoque"
verifica "alertas de reposição"                  200 "$(req "$BASE/api/estoque/alertas")" "CAM-29"
verifica "recusa saída maior que o saldo"        409 "$(req -X POST -H 'Content-Type: application/json' \
  -d '{"tipo":"SAIDA","quantidade":999,"motivo":"e2e"}' "$BASE/api/estoque/pecas/1/movimentacoes")" "insuficiente"

echo "Clientes"
verifica "busca cliente"                         200 "$(req "$BASE/api/clientes?busca=marina")" "Marina Lopes"

echo "Métricas"
if curl -s -o /dev/null "$PROMETHEUS/-/ready"; then
  # Espera até um ciclo de coleta para todos os alvos aparecerem.
  for _ in 1 2 3 4 5 6 7 8 9 10; do
    no_ar=$(curl -s "$PROMETHEUS/api/v1/query?query=sum(up)" | sed -n 's/.*"value":\[[^,]*,"\([0-9]*\)".*/\1/p')
    alvos=$(curl -s "$PROMETHEUS/api/v1/query?query=count(up)" | sed -n 's/.*"value":\[[^,]*,"\([0-9]*\)".*/\1/p')
    [ -n "$no_ar" ] && [ "$no_ar" = "$alvos" ] && [ "$alvos" -ge 9 ] && break
    sleep 3
  done
  total=$((total + 1))
  if [ -n "$no_ar" ] && [ "$no_ar" = "$alvos" ] && [ "$alvos" -ge 9 ]; then
    echo "  ok   Prometheus coleta $no_ar de $alvos alvos"
  else
    echo "  FALHA Prometheus: ${no_ar:-?} de ${alvos:-?} alvos no ar"; falhas=$((falhas + 1))
  fi
else
  echo "  (Prometheus não está acessível; verificação de métricas pulada)"
fi

echo
echo "$((total - falhas)) de $total verificações passaram."
[ "$falhas" -eq 0 ]
