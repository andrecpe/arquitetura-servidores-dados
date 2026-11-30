# Apresentação do Projeto 2

Deck **"Pedal de Bairro · Apresentação do Projeto 2"**, 13 slides, com roteiro de cerca de 16 minutos e notas do apresentador em cada slide.

- **Abrir e apresentar:** https://claude.ai/artifact/QHZA4NuNXmCs3QaUqPV4yK
  (privado: só abre para a conta dona; para outras pessoas, compartilhe pelo menu *Share*).
- **Baixar em PowerPoint ou PDF:** no deck, *Share › Export*. Salve o arquivo nesta pasta
  (ex.: `apresentacao-projeto2.pdf`) para ele ficar junto do código.
- **Fonte dos slides:** `project/` — `deck.json` (ordem e seções), `deck.css` (estilo) e
  `slides/*.html` (um arquivo por slide, com as notas em `<aside>`). É o formato do visualizador
  de Slides do Claude; os elementos `x-connector`, `x-shape` e as imagens `/_blob/` só aparecem
  completos nele.

| # | Slide | Seção |
|---|---|---|
| 1 | Capa | Abertura |
| 2 | Roteiro | Abertura |
| 3 | O negócio | Abertura |
| 4 | Arquitetura | Arquitetura |
| 5 | Demonstração | Arquitetura |
| 6 | Docker | Por dentro |
| 7 | Nginx e proxy | Por dentro |
| 8 | Domínio | Por dentro |
| 9 | CI/CD | Entrega |
| 10 | Diferenciais (HTTPS e cloud) | Entrega |
| 11 | Checklist | Fechamento |
| 12 | Próximos passos | Fechamento |
| 13 | Preparação (só para quem apresenta) | Fechamento |

> Atenção: o deck descreve a primeira versão (site estático com `site` + `proxy`). A versão atual
> do repositório — 6 microsserviços Quarkus, Angular, Postgres, Prometheus/Grafana e portões de
> qualidade — aparece no slide 12 como "em desenvolvimento".
