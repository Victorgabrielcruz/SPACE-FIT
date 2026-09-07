---
type: "query"
date: "2026-09-06T21:19:51.607441+00:00"
question: "consegue me dizer que tipo de arquitetura estamos trabalhando, pq sei que n é um mvc"
contributor: "graphify"
outcome: "useful"
source_nodes: ["Modular Monolith", "Spring Modulith Module Boundaries", "Module Ownership", "ArchitectureVerificationTest", "ProductRepository", "ProductRepositoryAdapter"]
---

# Q: consegue me dizer que tipo de arquitetura estamos trabalhando, pq sei que n é um mvc

## Answer

Expanded from original query via graph vocab: [architecture, modular, monolith, modulith, module, domain, application, api, port, adapter, infrastructure, event, spring, mvc]. O SPACE FIT usa um monólito modular em Spring Boot, com fronteiras verificadas pelo Spring Modulith. Internamente, cada módulo segue domain/application/infrastructure/api, aplicando DDD pragmático e ports-and-adapters/arquitetura hexagonal. Spring MVC ainda existe na borda HTTP via REST controllers, mas não define a arquitetura global e não há camada View no backend. Eventos internos e externos desacoplam módulos, sem transformar o sistema em microserviços.

## Outcome

- Signal: useful

## Source Nodes

- Modular Monolith
- Spring Modulith Module Boundaries
- Module Ownership
- ArchitectureVerificationTest
- ProductRepository
- ProductRepositoryAdapter