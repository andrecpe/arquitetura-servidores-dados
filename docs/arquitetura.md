# Diagrama da arquitetura · Pedal de Bairro

Arquitetura de **microsserviços simples**: um front Angular e seis serviços Quarkus pequenos, cada um dono do seu schema no Postgres, atrás de um único proxy reverso Nginx. Tudo roda em containers numa rede interna do Docker. Só o proxy (e, em `127.0.0.1`, o Grafana e o Prometheus) aparece para fora.

## 1. Caminho de uma visita

```mermaid
flowchart LR
    U["Navegador<br/>http://pedal-de-bairro.test"]
    H["Arquivo hosts<br/>pedal-de-bairro.test → 127.0.0.1<br/>(simula o DNS)"]
    U -- "1. resolve o nome" --> H
    U -- "2. 127.0.0.1:80" --> P

    subgraph Docker["Docker Compose · rede interna"]
        direction LR
        P["proxy<br/>Nginx 1.31 · proxy reverso<br/>Host, CSP, limite de taxa, TLS"]
        F["frontend<br/>Nginx · Angular 22"]
        subgraph API["Microsserviços Quarkus 3.40 · Java 21"]
            direction TB
            C["catalogo"]
            CL["clientes"]
            O["orcamentos"]
            A["agenda"]
            OS["ordens"]
            E["estoque"]
        end
        DB[("Postgres 17<br/>schemas: catalogo, clientes,<br/>orcamentos, agenda, ordens, estoque")]

        P -- "/" --> F
        P -- "/api/catalogo" --> C
        P -- "/api/clientes" --> CL
        P -- "/api/orcamentos" --> O
        P -- "/api/agenda" --> A
        P -- "/api/ordens" --> OS
        P -- "/api/estoque" --> E
        O -. "REST + timeout/retry/fallback" .-> C
        C & CL & O & A & OS & E --> DB
    end
```

| Componente | Papel | Exposto no host? |
|---|---|---|
| `hosts` | Faz o papel do DNS: aponta o domínio fictício para a máquina local | – |
| `proxy` | Ponto único de entrada. Escolhe o destino pelo caminho, recusa hosts desconhecidos (444), aplica cabeçalhos de segurança e CSP, limita a API a 20 req/s por IP, faz gzip e logs e, no modo HTTPS, termina o TLS. Descobre réplicas novas pelo DNS do Docker. | Sim, só em `127.0.0.1:80` (e `:443`) |
| `frontend` | Servidor web: entrega o Angular compilado, com fallback de rotas e cache longo para arquivos com hash | Não |
| 6 microsserviços | Servidores de aplicação: regras de negócio e API REST, cada um com seu schema e suas migrações (Flyway) | Não |
| `postgres` | Banco único com um schema por serviço: um serviço não lê as tabelas do outro | Não |

## 2. Os seis microsserviços

| Serviço | Responsabilidade | Destaques |
|---|---|---|
| `catalogo` | Serviços e preços de referência | Filtro por categoria e por ids; desativa sem apagar |
| `clientes` | Clientes e bicicletas | Telefone normalizado e único; busca por nome ou telefone |
| `orcamentos` | Pedidos de orçamento do site | Chama o catálogo para estimar o valor, com timeout, nova tentativa e fallback; máquina de estados do pedido |
| `agenda` | Horários livres e reservas | Grade de funcionamento, 2 vagas por horário, trava pessimista contra reserva dupla |
| `ordens` | Ordens de serviço e acompanhamento | Transições de etapa validadas e histórico; acompanhamento público exige código e final do telefone |
| `estoque` | Peças, entradas e saídas | Saldo nunca negativo (trava na linha), alertas de reposição e métrica de peças a repor |

## 3. Observabilidade (open source)

```mermaid
flowchart LR
    subgraph Alvos
        S["6 microsserviços<br/>Micrometer /q/metrics"]
        NX["nginx-exporter<br/>lê stub_status do proxy"]
        PX["postgres-exporter"]
    end
    PR["Prometheus<br/>coleta a cada 15 s<br/>descoberta por DNS<br/>5 regras de alerta"]
    G["Grafana<br/>painel provisionado"]
    S --> PR
    NX --> PR
    PX --> PR
    PR --> G
```

## 4. Pipeline CI/CD

```mermaid
flowchart LR
    D["git push / PR"] --> L["lint<br/>Hadolint, ShellCheck,<br/>Compose, promtool"]
    D --> B["backend<br/>Checkstyle, 50 testes,<br/>JaCoCo ≥ 80%"]
    D --> FR["frontend<br/>ESLint, Prettier, 27 testes,<br/>cobertura ≥ 75%, npm audit"]
    L & B & FR --> I["integracao<br/>bake das 8 imagens, Compose,<br/>E2E, escala, HTTPS, Trivy"]
    I -- "push na main" --> PU["publicar<br/>ghcr.io: :sha e :latest"]
    PU --> HM["homologacao<br/>pull das imagens publicadas,<br/>sobe e testa"]
    I -- "pull request" --> X["só valida"]
```

## 5. Produção (proposta)

```mermaid
flowchart LR
    U["Visitante"] --> DNS["DNS público<br/>pedaldebairro.com.br<br/>A → IP fixo da VM"]
    DNS --> VM
    subgraph VM["VM na nuvem (AWS Lightsail 2 GB)"]
        P["proxy Nginx<br/>Let's Encrypt :443"] --> APP["frontend + 6 serviços"]
        APP --> DB[("Postgres<br/>volume + snapshot diário")]
    end
    R["ghcr.io<br/>imagens testadas"] -. "docker compose pull" .-> VM
```

Legenda: retângulos são componentes, cilindros são bancos de dados, setas cheias são tráfego, setas tracejadas são chamadas opcionais ou entrega de imagens.
