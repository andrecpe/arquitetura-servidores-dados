# Pedal de Bairro · Projeto 2: Meu Negócio na Nuvem

[![CI - Pedal de Bairro](https://github.com/andrecpe/arquitetura-servidores-dados/actions/workflows/ci.yml/badge.svg)](https://github.com/andrecpe/arquitetura-servidores-dados/actions/workflows/ci.yml)

Site institucional de uma **oficina de bicicletas fictícia**, com serviços, horários e botão para pedir orçamento. Ele é publicado com Docker, um Nginx como proxy reverso, o domínio simulado `pedal-de-bairro.test` e um pipeline de CI/CD no GitHub Actions.

![Site no navegador](docs/prints/site-pedal-de-bairro.png)

## Como rodar

Pré-requisitos: Docker Desktop (com Compose v2) e Git.

```powershell
# 1. Subir site e proxy (o proxy só sobe depois que o site está saudável)
docker compose up -d --build --wait

# 2. Simular o DNS (PowerShell como Administrador, uma vez só)
powershell -ExecutionPolicy Bypass -File scripts\configurar-hosts.ps1

# 3. Abrir no navegador
start http://pedal-de-bairro.test

# Encerrar
docker compose down
```

Sem editar o `hosts`, dá para testar o proxy informando o domínio no cabeçalho:

```powershell
curl.exe -fsS -H "Host: pedal-de-bairro.test" http://127.0.0.1/
```

No Linux e no macOS, adicione `127.0.0.1 pedal-de-bairro.test` em `/etc/hosts` com `sudo`.

**A porta 80 está ocupada?** Em `docker-compose.yml`, troque `"127.0.0.1:80:80"` por `"127.0.0.1:8081:80"` e acesse `http://pedal-de-bairro.test:8081`.

### Com HTTPS (diferencial)

```sh
sh scripts/gerar-certificado.sh            # Git Bash, Linux ou macOS
docker compose -f docker-compose.yml -f docker-compose.https.yml up -d --build --wait
```

`http://pedal-de-bairro.test` redireciona para `https://pedal-de-bairro.test`. O navegador vai avisar que o certificado é autoassinado: isso é esperado.

## Estrutura

```
pedal-de-bairro/
├── site/                     # servidor web: conteúdo estático
│   ├── Dockerfile            # nginx:1.29-alpine + healthcheck
│   ├── nginx.conf            # servidor interno (cache, sem versão no cabeçalho)
│   ├── index.html
│   └── estilo.css
├── proxy/                    # proxy reverso: único ponto de entrada
│   ├── Dockerfile
│   ├── nginx.conf            # HTTP: server_name, proxy_pass, 444, cabeçalhos
│   └── https.conf            # variante com TLS e redirecionamento 80 → 443
├── docker-compose.yml        # orquestra site + proxy na rede "interna"
├── docker-compose.https.yml  # sobreposição que liga o HTTPS
├── scripts/
│   ├── configurar-hosts.ps1  # adiciona/remove o domínio no hosts do Windows
│   └── gerar-certificado.sh  # certificado autoassinado com SAN
├── .github/workflows/ci.yml  # pipeline CI/CD
└── docs/
    ├── arquitetura.md        # diagramas (visita, pipeline, produção)
    └── prints/               # evidências
```

## Arquitetura

O diagrama completo, com legenda, está em [docs/arquitetura.md](docs/arquitetura.md).

```mermaid
flowchart LR
    U["Navegador"] -- "pedal-de-bairro.test" --> H["hosts → 127.0.0.1"]
    U -- "127.0.0.1:80" --> P["proxy (Nginx)"]
    P -- "rede interna" --> S["site (Nginx)"]
    G["git push"] --> A["GitHub Actions: build → up → testes"] --> R["ghcr.io"]
```

## Decisões

**Servidor: Nginx em vez de Apache.** Para conteúdo estático e proxy reverso, o Nginx usa menos memória, porque trabalha orientado a eventos, e tem uma configuração de proxy (`proxy_pass`, `upstream`) mais direta. O Apache faria sentido com `.htaccess` por diretório ou com módulos como `mod_php`, que este site não usa. Usar o mesmo software nos dois papéis também diminui o que precisa ser aprendido e mantido.

**Proxy separado do site.** O enunciado pede o proxy reverso, e separar os papéis tem vantagens reais:
- só o proxy é publicado no host, e o `site` fica apenas na rede `interna`;
- TLS, cabeçalhos de segurança, gzip, logs e a regra de recusar hosts desconhecidos ficam num lugar só;
- trocar ou escalar o site (por exemplo, por uma aplicação em Node ou PHP) não muda nada para o visitante.

**Imagens.** As duas usam `nginx:1.29-alpine`: a versão é fixa e a imagem é pequena. Cada uma tem um `HEALTHCHECK`, e o Compose usa `depends_on: condition: service_healthy` para o proxy só subir depois que o site responde. As portas são publicadas em `127.0.0.1` para a demonstração não ficar aberta na rede da escola. O `.dockerignore` do site deixa só os arquivos necessários no contexto de build.

**Domínio.** O sufixo `.test` é reservado para testes (RFC 2606), então nunca vai colidir com um domínio real. Ele também evita o `.local`, que no Windows e no macOS pode cair no mDNS, e o `.dev`, que obriga HTTPS no navegador. A simulação usa o arquivo `hosts`, como na Aula 4. Em produção, ele seria trocado por um registro `A` num provedor de DNS (veja a seção Cloud).

**CI/CD: GitHub Actions.** É integrado ao repositório, gratuito para repositórios públicos e não precisa de servidor próprio, ao contrário do Jenkins. O pipeline (`.github/workflows/ci.yml`) roda em todo push e pull request:
1. valida o `docker-compose.yml`;
2. constrói as imagens;
3. sobe os serviços e espera os healthchecks;
4. valida a configuração com `nginx -t`;
5. testa o proxy como um navegador faria: a página precisa conter "Pedal de Bairro", o `/healthz` precisa responder e um Host desconhecido precisa ser recusado;
6. testa o HTTPS: o HTTP responde 301 e o HTTPS responde 200.

No push na `main`, as imagens que passaram nos testes são publicadas no GitHub Container Registry com as tags `latest` e o SHA do commit. A publicação usa o `GITHUB_TOKEN`, então não há senha para cadastrar. A tag de SHA permite voltar para qualquer versão. Em caso de falha, o pipeline imprime os logs dos containers e sempre encerra o ambiente.

**HTTPS (diferencial, Aula 4).** O certificado é autoassinado, com Subject Alternative Name (SAN), gerado pelo `openssl`. O Nginx usa TLS 1.2 e 1.3 e redireciona a porta 80 para a 443. Num domínio público, o certificado viria do **Let's Encrypt** com o `certbot` (desafio HTTP-01 na porta 80), com renovação automática a cada 60 a 90 dias. O resto do `https.conf` não muda: só os caminhos de `ssl_certificate` apontariam para `/etc/letsencrypt/live/<domínio>/`.

## Cloud: onde o site ficaria em produção (diferencial, Aula 6)

| Opção | Operação | Custo mensal aproximado* | Escala | Encaixe para a oficina |
|---|---|---|---|---|
| On-premises (PC na oficina) | Você cuida de hardware, energia, link, IP fixo e segurança | Baixo em dinheiro, alto em trabalho e risco | Limitada ao link | Ruim: cai junto com a internet da loja |
| **AWS Lightsail** (VM + Docker Compose) | VM pronta, IP fixo, snapshots | Cerca de US$ 5 | Troca de plano ou balanceador | **Escolhida**: roda o mesmo Compose do notebook |
| Azure (App Service para containers) | Gerenciado, deploy direto do registro | A partir de cerca de US$ 13 no plano Basic | Escala automática nos planos pagos | Boa, mas cara para um site estático |
| GCP (Cloud Run) | Sem servidor, escala até zero | Perto de zero com pouco tráfego | Automática | Boa, mas o proxy Nginx sai do controle do projeto, porque o Google faz esse papel |

\* Valores de referência das páginas de preços públicas. Podem mudar.

**Escolha: AWS Lightsail.** É a opção que reaproveita exatamente o que foi construído e demonstrado: `docker compose pull && docker compose up -d` com as imagens do `ghcr.io`, o mesmo `nginx.conf` e o Let's Encrypt no proxy. O custo é previsível, e o IP fixo facilita o registro `A`. O domínio seria registrado num provedor como o Registro.br, para `.com.br`, ou a GoDaddy. O DNS ficaria no próprio Registro.br ou num DNS gerenciado (Route 53 ou Azure DNS), apontando `pedaldebairro.com.br` para o IP da VM. Se o tráfego crescer, o próximo passo seria uma CDN na frente do proxy.

## Checklist de entrega (Projeto2.md)

| Item obrigatório | Onde está | Situação |
|---|---|---|
| Diagrama da arquitetura | [docs/arquitetura.md](docs/arquitetura.md) | Feito |
| Dockerfile | [site/Dockerfile](site/Dockerfile), [proxy/Dockerfile](proxy/Dockerfile) | Feito |
| docker-compose.yml | [docker-compose.yml](docker-compose.yml) | Feito |
| Nginx configurado | [proxy/nginx.conf](proxy/nginx.conf), proxy reverso com `server_name` | Feito |
| CI/CD | [.github/workflows/ci.yml](.github/workflows/ci.yml) | Feito: [execução verde no GitHub Actions](https://github.com/andrecpe/arquitetura-servidores-dados/actions/runs/46342950447), com imagens publicadas no ghcr.io |
| Simulação de domínio | [scripts/configurar-hosts.ps1](scripts/configurar-hosts.ps1) | Script pronto; precisa rodar como Administrador |
| Print do site no navegador | [docs/prints/](docs/prints/) | Captura feita; falta o print com a barra de endereço |

| Diferencial | Onde está |
|---|---|
| HTTPS / certificado | [proxy/https.conf](proxy/https.conf), [docker-compose.https.yml](docker-compose.https.yml), [scripts/gerar-certificado.sh](scripts/gerar-certificado.sh) |
| Hospedagem em cloud | Seção Cloud acima |
