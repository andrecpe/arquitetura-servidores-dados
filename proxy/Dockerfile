# syntax=docker/dockerfile:1
# Proxy reverso com a configuração embutida: a mesma imagem roda no notebook, no CI e em produção.
# Base "unprivileged": o Nginx roda como usuário comum e escuta em portas altas (8080/8443);
# o Compose mapeia 127.0.0.1:80 -> 8080 e 127.0.0.1:443 -> 8443.
FROM nginxinc/nginx-unprivileged:1.31-alpine

LABEL org.opencontainers.image.title="pedal-proxy" \
      org.opencontainers.image.description="Proxy reverso Nginx da Pedal de Bairro" \
      org.opencontainers.image.source="https://github.com/andrecpe/arquitetura-servidores-dados"

# Correção de segurança enquanto a imagem base não é republicada:
# CVE-2026-111497 (brotli-libs, crítica, corrigida na 1.2.1-r0). Remover quando a base trouxer a versão nova.
USER 0
RUN apk add --no-cache --upgrade "brotli-libs>=1.2.1-r0"
USER 101

# Arquivos .inc não são carregados sozinhos pelo "include conf.d/*.conf" padrão.
COPY upstreams.conf /etc/nginx/conf.d/upstreams.conf.inc
COPY comum.conf     /etc/nginx/conf.d/comum.conf.inc
COPY nginx.conf     /etc/nginx/conf.d/default.conf

EXPOSE 8080 8443 8081

HEALTHCHECK --interval=10s --timeout=3s --start-period=5s --retries=3 \
  CMD ["wget", "-q", "-O", "/dev/null", "--header", "Host: pedal-de-bairro.test", "http://127.0.0.1:8080/healthz"]
