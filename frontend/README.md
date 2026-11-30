# Pedal de Bairro · front Angular

Angular 22 (standalone, signals, zoneless). Veja o [README principal](../README.md) para a arquitetura completa.

| Comando | O que faz |
|---|---|
| `npm start` | `ng serve` com proxy de `/api` para o Nginx em `127.0.0.1:80` (suba a stack antes) |
| `npm run lint` | ESLint (inclui regras de acessibilidade dos templates) |
| `npm run format:check` | Prettier |
| `npm run test:ci` | Vitest com cobertura e limites mínimos (definidos em `angular.json`) |
| `npm run build` | Build de produção em `dist/frontend/browser` |
