# Pedal de Bairro · Projeto 2: Meu Negócio na Nuvem

[![CI/CD - Pedal de Bairro](https://github.com/andrecpe/arquitetura-servidores-dados/actions/workflows/ci.yml/badge.svg)](https://github.com/andrecpe/arquitetura-servidores-dados/actions/workflows/ci.yml)

Site de uma **oficina de bicicletas fictícia**, publicado com Docker atrás de um proxy reverso Nginx, com domínio simulado (`pedal-de-bairro.test`), coleta de métricas e pipeline de CI/CD.

- **Front:** Angular 22, zoneless e com signals.
- **Back:** seis microsserviços **Quarkus 3.40** (Java 21).
- **Banco:** **Postgres 17**, com um schema por serviço.
- **Métricas:** Prometheus e Grafana.

![Página inicial](docs/prints/inicio.png)

**Apresentação:** [docs/apresentacao](docs/apresentacao/) — deck com roteiro e notas do apresentador ([abrir no Claude](https://claude.ai/artifact/QHZA4NuNXmCs3QaUqPV4yK)).

## As seis aplicações

| Aplicação | Para quem | O que faz |
|---|---|---|
| **Catálogo** | Cliente | Lista os serviços com preços de referência |
| **Orçamentos** | Cliente e oficina | Pedido pelo site com estimativa ao vivo (consulta o catálogo); a oficina responde e o cliente aprova |
| **Agenda** | Cliente | Mostra horários livres (2 mecânicos por horário) e reserva |
| **Ordens de serviço** | Cliente e oficina | A oficina avança as etapas do reparo; o cliente acompanha com o código e o final do telefone |
| **Estoque** | Oficina | Peças, entradas e saídas, e alertas de reposição |
| **Clientes** | Oficina | Cadastro de clientes e das bicicletas de cada um |

Para testar o acompanhamento, use o código **PB-0001** com o final **0101**. O painel interno fica em `/oficina`.

## Como rodar

Pré-requisitos: Docker Desktop (Compose v2) e Git. Java, Maven e Node só são necessários para desenvolver fora do Docker.

```powershell
# 1. Subir tudo (13 containers). A primeira vez compila as imagens e leva alguns minutos.
docker compose up -d --build --wait

# 2. Simular o DNS (PowerShell como Administrador, uma vez só)
powershell -ExecutionPolicy Bypass -File scripts\configurar-hosts.ps1

# 3. Testar ponta a ponta (17 verificações pelo proxy)
sh scripts/teste-e2e.sh

# Encerrar (os dados ficam no volume; acrescente -v para apagar)
docker compose down
```

| Endereço | O que é |
|---|---|
| http://pedal-de-bairro.test | Site (todas as rotas passam pelo proxy) |
| http://127.0.0.1:3000 | Grafana: painel "Pedal de Bairro" (abre sem login; administrador `admin`/`admin-local`) |
| http://127.0.0.1:9090 | Prometheus: alvos em `/targets`, alertas em `/alerts` |

Sem editar o `hosts`, dá para chamar o proxy informando o domínio no cabeçalho:

```powershell
curl.exe -H "Host: pedal-de-bairro.test" http://127.0.0.1/api/catalogo/servicos
```

As senhas padrão servem só para a demonstração local. Para trocá-las, copie `.env.example` para `.env`. **Porta 80 ocupada?** Troque `"127.0.0.1:80:8080"` por `"127.0.0.1:8081:8080"` no serviço `proxy` e acesse `http://pedal-de-bairro.test:8081`.

### Desenvolvimento

```powershell
docker compose -f docker-compose.yml -f docker-compose.dev.yml up -d --build --wait
```

Nesse modo:
- o front roda com `ng serve` e o código montado do disco, então salvar um arquivo recarrega o navegador (pelo próprio proxy);
- o Postgres fica acessível em `127.0.0.1:5432`;
- os serviços registram logs em nível DEBUG.

Para editar um serviço com hot reload, rode-o fora do Docker com `cd services && mvn quarkus:dev -pl catalogo -am`. O Quarkus sobe sozinho um Postgres descartável (Dev Services).

### Escalar um serviço

```sh
sh scripts/teste-escala.sh 3
```

O script sobe 3 réplicas do catálogo e faz 30 requisições pelo proxy. O proxy descobre as réplicas pelo DNS do Docker (`server catalogo:8080 resolve`), sem reiniciar. Cada resposta traz o cabeçalho `X-Instancia`, com o container que respondeu. Resultado medido: 10, 10 e 10 requisições, uma divisão por igual. O Prometheus também encontra as réplicas sozinho, por descoberta via DNS.

### HTTPS (diferencial)

```sh
sh scripts/gerar-certificado.sh
docker compose -f docker-compose.yml -f docker-compose.https.yml up -d --build --wait
```

`http://` redireciona para `https://`. O certificado é autoassinado, então o navegador vai mostrar um aviso.

## Estrutura

```
pedal-de-bairro/
├── frontend/                  # Angular 22 (Dockerfile multi-stage → nginx-unprivileged)
├── services/                  # Maven multi-módulo, um Dockerfile para os 6 serviços
│   ├── comum/                 # erros padronizados, X-Instancia, histograma de métricas
│   ├── catalogo/ clientes/ orcamentos/ agenda/ ordens/ estoque/
│   └── checkstyle.xml
├── proxy/                     # nginx.conf (HTTP), https.conf, comum.conf, upstreams.conf
├── observabilidade/           # prometheus.yml, alertas.yml, Grafana provisionado
├── scripts/                   # teste-e2e.sh, teste-escala.sh, gerar-certificado.sh, configurar-hosts.ps1
├── docker-compose.yml         # stack completa (13 containers)
├── docker-compose.dev.yml     # sobreposição de desenvolvimento
├── docker-compose.https.yml   # sobreposição com TLS
├── .github/workflows/ci.yml   # pipeline CI/CD
├── .github/dependabot.yml     # atualização automática de dependências
└── docs/                      # arquitetura.md (diagramas) e prints/
```

## Arquitetura

Os diagramas completos, com legenda, estão em [docs/arquitetura.md](docs/arquitetura.md): visita, microsserviços, observabilidade, pipeline e produção.

```mermaid
flowchart LR
    U["Navegador"] -- "pedal-de-bairro.test → 127.0.0.1" --> P["proxy Nginx"]
    P -- "/" --> F["frontend Angular"]
    P -- "/api/*" --> S["6 microsserviços Quarkus"]
    S --> DB[("Postgres<br/>1 schema por serviço")]
    S -. "/q/metrics" .-> PR["Prometheus"] --> G["Grafana"]
```

## Qualidade de software

Cada item abaixo é um **portão** no pipeline: se falhar, o pull request não passa e nada é publicado.

| Camada | Ferramenta | Regra | Resultado atual |
|---|---|---|---|
| Java | **Checkstyle** | Estilo e erros comuns ([checkstyle.xml](services/checkstyle.xml)) | 0 violações |
| Java | **JUnit 5 + REST Assured** com Postgres real (Dev Services) | Todos passam | 50 testes |
| Java | **JaCoCo** | ≥ 80% das linhas por serviço | 94% a 100% |
| Angular | **ESLint** (angular-eslint, inclusive regras de acessibilidade) | Sem erros | ok |
| Angular | **Prettier** | Formatação padronizada | ok |
| Angular | **Vitest** | Todos passam; ≥ 75% de linhas e instruções | 27 testes, 94% |
| Angular | **npm audit** | Nenhuma vulnerabilidade alta nas dependências de produção | 0 |
| Docker | **Hadolint** | Boas práticas de Dockerfile | 0 avisos |
| Scripts | **ShellCheck** | Erros de shell | 0 avisos |
| Imagens | **Trivy** | Nenhuma CVE crítica com correção disponível | 0 (veja abaixo) |
| Sistema | **teste-e2e.sh** | Fluxos reais pelo proxy, segurança e métricas | 17 de 17 |
| Sistema | **teste-escala.sh** | O proxy distribui entre todas as réplicas | 3 de 3 |
| Dependências | **Dependabot** | PRs semanais de Maven, npm, imagens Docker e Actions | – |

O Trivy encontrou uma CVE crítica real no `brotli-libs` da imagem base do Nginx (CVE-2026-111497, corrigida na 1.2.1-r0). Os Dockerfiles do `frontend` e do `proxy` atualizam esse pacote até a imagem base ser republicada.

## Métricas coletadas

| Fonte | Exemplos |
|---|---|
| Microsserviços (Micrometer) | Requisições, erros e latência p95/p99 por serviço e rota; heap e GC da JVM; pool de conexões |
| Negócio | `pedal_orcamentos_criados_total`, `pedal_agendamentos_criados_total`, `pedal_ordens_etapas_total{status}`, `pedal_estoque_pecas_para_repor` |
| Proxy (nginx-exporter) | Requisições por segundo; conexões ativas e em espera |
| Banco (postgres-exporter) | Disponibilidade, conexões por estado, tamanho |

Alertas configurados: serviço fora, banco fora, p95 acima de 500 ms, mais de 5% de erros 5xx e peças para repor. Eles aparecem em `/alerts` no Prometheus. Em produção, um Alertmanager os enviaria por e-mail ou Telegram.

![Painel do Grafana](docs/prints/grafana.png)

## CI/CD

Arquivo: [.github/workflows/ci.yml](.github/workflows/ci.yml).

| Job | Quando roda | O que faz |
|---|---|---|
| `lint` | Sempre | Hadolint, ShellCheck, validação dos 3 Compose, `promtool check config` |
| `backend` | Sempre | `mvn verify`: Checkstyle, testes com Postgres real e portão JaCoCo; publica o resumo da cobertura e os relatórios |
| `frontend` | Sempre | ESLint, Prettier, Vitest com portão de cobertura, `npm audit` e build de produção |
| `integracao` | Depois dos três acima | `docker buildx bake` das 8 imagens com cache do GitHub Actions, Compose, `nginx -t`, E2E, escala, HTTPS e Trivy |
| `publicar` | Push na `main` | Publica as 8 imagens no ghcr.io com a tag do commit (permite rollback) e `latest` |
| `homologacao` | Depois de publicar | Deploy simulado: baixa as imagens publicadas, sobe sem compilar nada e roda o teste de fumaça |

Boas práticas aplicadas:
- os três primeiros jobs rodam em paralelo;
- um push novo cancela a execução anterior (`concurrency`);
- cada job tem tempo máximo e as permissões mínimas de que precisa;
- nenhuma senha é cadastrada, porque o `GITHUB_TOKEN` basta;
- a homologação testa exatamente as imagens que iriam para produção.

## Decisões

**Microsserviços em vez de monólito (Aula 2).** O site é pequeno, então um monólito bastaria. A divisão em 6 serviços foi feita para demonstrar o que o proxy reverso resolve e as consequências da escolha:
- cada serviço sobe, escala e falha sozinho; o catálogo escalou para 3 réplicas sem mexer nos outros;
- cada serviço é dono dos seus dados, com um schema e migrações Flyway próprios;
- a comunicação entre serviços tem um custo: o serviço de orçamentos chama o catálogo com timeout, uma nova tentativa e fallback (SmallRye Fault Tolerance); se o catálogo cair, o pedido é aceito sem estimativa em vez de falhar.

O preço é mais containers, mais memória e uma operação mais complexa. É por isso que as métricas e os testes ponta a ponta deixaram de ser opcionais.

**Servidor web e servidor de aplicação (Aulas 2 e 3).**
- *Servidores web* (Nginx): o `frontend` entrega arquivos estáticos, e o `proxy` roteia, protege e termina o TLS. O Nginx é orientado a eventos, usa pouca memória e tem upstream dinâmico (`resolve`).
- *Servidores de aplicação* (Quarkus): os seis serviços executam regras de negócio.

O Quarkus sobe rápido, usa pouca memória para Java e tem Dev Services, que sobem um Postgres real nos testes. Ele também traz saúde (`/q/health`), métricas (`/q/metrics`) e OpenAPI prontos.

**Angular.** Front em componentes standalone, com signals e sem zone.js, e páginas carregadas sob demanda: o pacote inicial transfere 83 kB. Os formulários são reativos e validados. A interface trata carregamento, erro e vazio, e usa recursos de acessibilidade (rótulos, `aria-live`, foco visível, menu de celular).

**Postgres, um schema por serviço.** Um único servidor é mais simples de operar na demonstração. Os schemas separados mantêm o isolamento: um serviço não lê as tabelas de outro. O próximo passo seria um usuário de banco por serviço, com permissão só no próprio schema.

**Boas práticas de Docker (Aula 1).**

| Prática | Como foi aplicada |
|---|---|
| Imagens pequenas e reprodutíveis | Build multi-stage; tags com versão fixa; `.dockerignore`; um Dockerfile para os 6 serviços, com o estágio de build compartilhado |
| Sem root | Serviços com uid 10001; Nginx `unprivileged` (uid 101) em portas altas |
| Container endurecido | `read_only`, `tmpfs` em `/tmp`, `cap_drop: ALL`, `no-new-privileges` |
| Recursos limitados | Limites de CPU e memória por container; a JVM usa 75% do limite (`MaxRAMPercentage`) |
| Saúde e ordem de subida | `HEALTHCHECK` em todas as imagens; `depends_on: service_healthy` |
| Pouca exposição | Só o proxy, o Grafana e o Prometheus publicados, e apenas em `127.0.0.1`; banco e serviços só na rede interna |
| Dev e produção | O mesmo Compose, com sobreposição para desenvolvimento (`docker-compose.dev.yml`) |
| Segredos | Senhas por variável de ambiente (`.env`, fora do Git) |

**Domínio.** O sufixo `.test` é reservado para testes (RFC 2606), então nunca colide com um domínio real. Ele também evita o `.local`, que pode cair no mDNS, e o `.dev`, que obriga HTTPS no navegador.

## DNS e domínio (Aula 4)

**Domínio privado e público.** `pedal-de-bairro.test` é *privado*: só existe no arquivo `hosts` desta máquina. Em produção, o domínio *público* `pedaldebairro.com.br` seria registrado e teria estes registros:

| Tipo | Nome | Valor | Para quê |
|---|---|---|---|
| A | `pedaldebairro.com.br` | IP fixo da VM (ex.: 203.0.113.10) | Endereço do site |
| CNAME | `www` | `pedaldebairro.com.br` | `www` aponta para o mesmo lugar |
| CAA | `pedaldebairro.com.br` | `0 issue "letsencrypt.org"` | Só o Let's Encrypt pode emitir certificados |
| MX | `pedaldebairro.com.br` | Provedor de e-mail | Receber `orcamento@` |
| TXT | `pedaldebairro.com.br` | `v=spf1 ...` | Evitar que os e-mails da oficina caiam no spam |

| Provedor | Registro do domínio | DNS gerenciado | Observação |
|---|---|---|---|
| **Registro.br** | `.com.br` (cerca de R$ 40/ano) | Gratuito, básico | Único registrador oficial do `.br` |
| GoDaddy | `.com` e outros | Incluído | Painel simples, renovação mais cara |
| Azure DNS | Não registra | Pago por zona e consulta | Bom se a infraestrutura já estiver no Azure |
| AWS Route 53 | `.com` e outros | Pago por zona e consulta | Integra com Lightsail e EC2 e tem health checks |

**Escolha:** domínio no Registro.br e DNS no próprio Registro.br ou no Route 53, se a VM ficar na AWS.

**Certificado.** Em produção, o TLS viria do **Let's Encrypt**, com o `certbot` validando pelo desafio HTTP-01 na porta 80 e renovando automaticamente. O [https.conf](proxy/https.conf) não muda; só os caminhos de `ssl_certificate` passariam a apontar para `/etc/letsencrypt/live/pedaldebairro.com.br/`.

## Ciclo de vida da aplicação (Aula 5)

```mermaid
flowchart LR
    A["branch<br/>feature/agenda-feriados"] --> B["pull request"]
    B --> C["CI: lint, testes,<br/>cobertura, E2E, Trivy"]
    C -- "verde + revisão" --> D["merge na main"]
    D --> E["publicar imagens<br/>:sha e :latest"]
    E --> F["homologação<br/>(automática)"]
    F -- "aprovação manual" --> G["produção<br/>docker compose pull && up -d"]
    G -. "problema? volta para a :sha anterior" .-> E
```

1. Cada mudança nasce num branch e entra por pull request. O ideal é proteger a `main`, exigindo o CI verde e uma revisão antes do merge.
2. O CI valida tudo antes do merge. O Dependabot também abre PRs, que passam pelos mesmos portões.
3. Depois do merge, a imagem é publicada com a tag do commit, então cada versão em produção é rastreável até o código.
4. A homologação roda sozinha. Para a produção, o ambiente `producao` do GitHub pode exigir aprovação manual antes do deploy na VM.
5. Para voltar uma versão, basta usar a tag do commit anterior: `TAG=<sha> docker compose up -d`.

## Cloud: onde o site ficaria em produção (Aula 6)

A stack completa usa cerca de 1,6 GB de RAM (13 containers, medido com `docker stats`), então o comparativo considera uma máquina de 2 GB.

| Opção | Operação | Custo mensal aproximado* | Escala | Encaixe |
|---|---|---|---|---|
| On-premises (PC na oficina) | Você cuida de hardware, energia, link, IP fixo e segurança | Baixo em dinheiro, alto em trabalho e risco | Limitada ao link | Ruim: cai junto com a internet da loja |
| **AWS Lightsail** (VM 2 GB + Compose) | VM pronta, IP fixo, snapshots | Cerca de US$ 12 | Plano maior ou balanceador | **Escolhida**: roda o mesmo Compose testado no CI |
| Azure (Container Apps) | Gerenciado, escala por serviço | Variável; os 7 containers somam mais | Automática por serviço | Boa, mas exige reescrever o Compose |
| GCP (Cloud Run + Cloud SQL) | Sem servidor, escala até zero | Cloud Run perto de zero; o Cloud SQL sai a partir de cerca de US$ 10 | Automática | Boa, mas o Nginx deixa de ser o proxy do projeto |

\* Valores de referência das páginas de preços públicas. Podem mudar.

**Escolha: AWS Lightsail.** É a opção que reaproveita exatamente o que foi testado:

```sh
REGISTRO=ghcr.io/andrecpe TAG=<sha> docker compose pull && docker compose up -d --wait
```

Na VM ficariam o mesmo `nginx.conf`, o Let's Encrypt, snapshots diários do disco e um `pg_dump` noturno. Se o tráfego crescer, os passos seguintes seriam:
- uma CDN na frente do proxy;
- o Postgres num banco gerenciado (RDS);
- os serviços mais usados em um orquestrador (ECS ou Kubernetes).

## Checklist de entrega (Projeto2.md)

| Item obrigatório | Onde está | Situação |
|---|---|---|
| Diagrama da arquitetura | [docs/arquitetura.md](docs/arquitetura.md) | Feito |
| Dockerfile | [services/Dockerfile](services/Dockerfile), [frontend/Dockerfile](frontend/Dockerfile), [proxy/Dockerfile](proxy/Dockerfile) | Feito |
| docker-compose.yml | [docker-compose.yml](docker-compose.yml) (+ dev e HTTPS) | Feito |
| Nginx configurado | [proxy/](proxy/): proxy reverso para o front e 6 serviços | Feito |
| CI/CD | [.github/workflows/ci.yml](.github/workflows/ci.yml) | Feito: ver o selo no topo |
| Simulação de domínio | [scripts/configurar-hosts.ps1](scripts/configurar-hosts.ps1) | Script pronto; precisa rodar como Administrador |
| Print do site no navegador | [docs/prints/](docs/prints/) | Capturas feitas; falta o print com a barra de endereço |

| Diferencial | Onde está |
|---|---|
| HTTPS / certificado | [proxy/https.conf](proxy/https.conf), [docker-compose.https.yml](docker-compose.https.yml), [scripts/gerar-certificado.sh](scripts/gerar-certificado.sh) |
| Hospedagem em cloud | Seção Cloud acima |
| Métricas e alertas | [observabilidade/](observabilidade/) |
| Qualidade de software | Seção Qualidade acima |
| Apresentação | [docs/apresentacao/](docs/apresentacao/) |
