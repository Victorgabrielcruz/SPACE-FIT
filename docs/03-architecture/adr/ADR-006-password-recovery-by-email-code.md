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

A [decisão parcial do owner de 2026-11-06](../../09-management/decisions/owner-recovery-code-policy-2026-11-06.md) aprova formato, validade e orçamento de falhas do código e, em resposta posterior, processo ativo único por identidade e substituição do código em cada reenvio autorizado. Reenvio não renova orçamento/prazo nem reativa processo consumido/esgotado; concorrência não permite processos paralelos. A terceira resposta de 2026-11-06 aprova quota/intervalo por identidade, substituição após expiração/esgotamento e falha segura conforme o mesmo registro. PEND-TECH-001 permanece aberto para edge/IP; tecnologia de limiter, provider003 e login/cadastro não são decididos. O mesmo registro contém a liberação focal aprovada da dependência de Recovery002 somente para domínio/persistência/migration/testes locais; não libera endpoints, envio de e-mail, reset ou exposição produtiva, nem fecha Recovery001/PEND001. Implementação e validação concorrente permanecem ausentes. A [decisão do owner de 2026-11-05](../../09-management/decisions/owner-recovery-session-policy-2026-11-05.md) resolve PEND-TECH-002: invalidar automaticamente todas as sessões server-side, inclusive a atual, e exigir login normal após reset bem-sucedido, sem login automático. Troca de senha, consumo do recovery e invalidação segura exigem evidência sob falha e concorrência; não comunicar sucesso com revogação incompleta. A política está DECIDED; o fluxo de reset e essas garantias permanecem NOT IMPLEMENTED / NOT VALIDATED. A primitiva de revogação existente não demonstra essa integração.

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

2026-09-20; complemento de PEND-TECH-002 aprovado em 2026-11-05 e decisão parcial de PEND-TECH-001 em 2026-11-06.

## Responsável pela decisão

Proprietária do projeto
