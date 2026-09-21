# ADR-006 — Recuperação de senha por código temporário enviado por e-mail

## Estado

Aceito

## Contexto

Identity possui hashing seguro de senha e revogação de sessões server-side, mas a documentação atual exclui explicitamente o reset de senha. A proprietária adicionou ao escopo do MVP a recuperação por código temporário.

## Alternativas consideradas

- manter a recuperação de senha fora do MVP;
- usar link clicável de redefinição;
- usar código temporário enviado ao e-mail cadastrado.

## Decisão

O Spacefit oferecerá um fluxo de recuperação com resposta neutra e código criptograficamente seguro, expirável e de uso único, enviado por e-mail. O backend controla expiração, tentativas, validade após reenvio e rate limits. A representação persistida não deve expor o código em texto puro quando isso puder ser evitado. A validação bem-sucedida permite substituir a senha e consome o processo de recuperação; a auditoria não registra código ou senha.

Os parâmetros numéricos permanecem pendentes de desenho de segurança fundamentado em evidências. A revogação das sessões ativas é um detalhe de segurança pendente; a infraestrutura atual já permite invalidar todas as sessões de um principal, e essa é a recomendação técnica.

## Justificativa

O fluxo oferece recuperação de conta necessária enquanto trata explicitamente os riscos de enumeração, adivinhação, replay e concorrência.

## Consequências

- serão necessários novos modelos, casos de uso e endpoints em Identity, além da entrega por Notification;
- threat model específico e testes de abuso são obrigatórios;
- a documentação antiga que classifica reset como futuro está em conflito;
- constantes ou políticas do pickup-code não podem ser copiadas como se fossem política aprovada para recuperação de senha.

## Relacionamentos

FR-011; NFR-012; BR-029–031; SEC-IDENT-001; PEND-TECH-001–003; CONF-008–010.

## Data

2026-09-20

## Responsável pela decisão

Proprietária do projeto
