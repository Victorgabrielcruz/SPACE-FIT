---
type: "query"
date: "2026-09-06T23:07:07.925437+00:00"
question: "Diagnosticar print do login administrativo mostrando Não foi possível conectar ao servidor"
contributor: "graphify"
outcome: "useful"
source_nodes: ["LoginPage.tsx", "AuthClient", "Server-Side Session Authentication", ".csrf()"]
---

# Q: Diagnosticar print do login administrativo mostrando Não foi possível conectar ao servidor

## Answer

leness-feed? Expanded via graph vocab: [admin, login, backend, proxy, csrf, connection, server]. O documento GET /login em localhost:5174 retornou 200 e não representa a requisição de autenticação. Verificações locais posteriores mostraram GET /api/v1/auth/csrf respondendo 200 tanto diretamente em localhost:8080 quanto pelo proxy de localhost:5174, portanto frontend, proxy e backend estavam conectados no momento do diagnóstico. A mensagem genérica da LoginPage aparece para qualquer erro que não seja ApiClientError, especialmente NetworkError ou timeout; o print provavelmente foi capturado enquanto o backend estava indisponível ou antes de reiniciar. Filtrar Fetch/XHR e repetir o login revela as requests csrf e auth/login.

## Outcome

- Signal: useful

## Source Nodes

- LoginPage.tsx
- AuthClient
- Server-Side Session Authentication
- .csrf()