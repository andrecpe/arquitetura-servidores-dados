# syntax=docker/dockerfile:1
#
# Front Angular: compila com Node e serve os arquivos estáticos com Nginx sem root.

FROM node:26-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci --no-audit --no-fund
COPY . .
# Lint e testes rodam no job "frontend" do CI; aqui só o build de produção.
RUN npx ng build --configuration production


FROM nginxinc/nginx-unprivileged:1.31-alpine AS runtime
LABEL org.opencontainers.image.title="pedal-frontend" \
      org.opencontainers.image.description="Front Angular da Pedal de Bairro" \
      org.opencontainers.image.source="https://github.com/andrecpe/arquitetura-servidores-dados"

# Correção de segurança enquanto a imagem base não é republicada:
# CVE-2026-111497 (brotli-libs, crítica, corrigida na 1.2.1-r0). Remover quando a base trouxer a versão nova.
USER 0
RUN apk add --no-cache --upgrade "brotli-libs>=1.2.1-r0"
USER 101

COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/frontend/browser/ /usr/share/nginx/html/

# A imagem já roda como o usuário "nginx" (uid 101) e escuta na 8080.
EXPOSE 8080

HEALTHCHECK --interval=10s --timeout=3s --start-period=5s --retries=3 \
  CMD ["wget", "-q", "-O", "/dev/null", "http://127.0.0.1:8080/"]
