# Diagrama da arquitetura · Pedal de Bairro

Arquitetura **monolítica simples**: um único site estático, servido por um servidor web, atrás de um proxy reverso. Os dois rodam em containers separados e conversam por uma rede interna do Docker.

## 1. Caminho de uma visita

```mermaid
flowchart LR
    U["Navegador<br/>http://pedal-de-bairro.test"]
    H["Arquivo hosts<br/>pedal-de-bairro.test → 127.0.0.1<br/>(simula o DNS)"]
    subgraph Docker["Docker Compose · projeto pedal-de-bairro"]
        direction LR
        P["proxy<br/>Nginx 1.29 · proxy reverso<br/>porta 80 (443 com HTTPS)"]
        S["site<br/>Nginx 1.29 · servidor web<br/>arquivos estáticos · porta 80 interna"]
        P -- "proxy_pass http://site:80<br/>rede interna" --> S
    end
    U -- "1. resolve o nome" --> H
    H -- "2. 127.0.0.1" --> U
    U -- "3. GET / · Host: pedal-de-bairro.test<br/>127.0.0.1:80" --> P
```

| Componente | Papel | Exposto no host? |
|---|---|---|
| `hosts` | Faz o papel do DNS: aponta o domínio fictício para a máquina local | – |
| `proxy` | Ponto único de entrada: escolhe o site pelo `Host`, recusa hosts desconhecidos (444), adiciona cabeçalhos de segurança, gzip, logs e, no modo HTTPS, termina o TLS | Sim, só em `127.0.0.1:80` (e `:443`) |
| `site` | Servidor web que entrega `index.html` e `estilo.css` | Não: só pela rede `interna` |

## 2. Pipeline CI/CD

```mermaid
flowchart LR
    D["Dev<br/>git push"] --> G["GitHub<br/>repositório"]
    G --> A["GitHub Actions<br/>ci.yml"]
    subgraph CI["Job build-e-teste (ubuntu-latest)"]
        direction LR
        B1["compose config"] --> B2["build das imagens<br/>site e proxy"] --> B3["compose up --wait"] --> B4["nginx -t"] --> B5["curl pelo domínio<br/>+ healthz + host 444"] --> B6["teste HTTPS<br/>301 → 200"]
    end
    A --> B1
    B6 -- "push na main" --> R["ghcr.io<br/>pedal-site / pedal-proxy<br/>:latest e :sha"]
    B6 -- "pull request" --> X["só valida"]
```

## 3. Produção (proposta, diferencial)

```mermaid
flowchart LR
    U["Visitante"] --> DNS["DNS público<br/>pedaldebairro.com.br<br/>registro A → IP da VM"]
    DNS --> VM
    subgraph VM["VM na nuvem (ex.: AWS Lightsail)"]
        P["proxy Nginx<br/>Let's Encrypt :443"] --> S["site"]
    end
    R["ghcr.io<br/>imagens testadas"] -. "docker compose pull" .-> VM
```

Legenda: retângulos são componentes; setas cheias são tráfego; setas tracejadas são entrega de imagens.
