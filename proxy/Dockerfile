# Imagem do proxy reverso, com a configuração já embutida.
# Assim a mesma imagem roda igual no notebook, no CI e em produção.
# A sintaxe é validada com "nginx -t" no pipeline, depois que a rede do Compose existe
# (o upstream "site" só é resolvido dentro dela).
FROM nginx:1.29-alpine

LABEL org.opencontainers.image.title="pedal-proxy" \
      org.opencontainers.image.description="Proxy reverso Nginx da Pedal de Bairro"

COPY nginx.conf /etc/nginx/conf.d/default.conf

EXPOSE 80 443

HEALTHCHECK --interval=10s --timeout=3s --start-period=5s --retries=3 \
  CMD wget -q -O /dev/null --header "Host: pedal-de-bairro.test" http://127.0.0.1/healthz || exit 1
