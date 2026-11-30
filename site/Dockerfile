# Imagem do site estático da Pedal de Bairro.
# Base Alpine: imagem pequena (~20 MB) e com menos pacotes para manter.
FROM nginx:1.29-alpine

LABEL org.opencontainers.image.title="pedal-site" \
      org.opencontainers.image.description="Site institucional da oficina Pedal de Bairro"

# Configuração própria do servidor do site (cache, sem versão do Nginx no cabeçalho).
COPY nginx.conf /etc/nginx/conf.d/default.conf

# Conteúdo estático.
COPY index.html estilo.css /usr/share/nginx/html/

EXPOSE 80

# O Compose só libera o proxy quando o site responde.
HEALTHCHECK --interval=10s --timeout=3s --start-period=5s --retries=3 \
  CMD wget -q --spider http://127.0.0.1/ || exit 1
