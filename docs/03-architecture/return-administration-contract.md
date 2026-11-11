# Operação administrativa de Return

A Sprint 17 implementa comandos administrativos locais de análise, autorização, recebimento, inspeção, resolução e registro de chegada excepcional. O agregado continua na fronteira Order. O OWNER recebe permissões distintas para cada ação. O perfil de operador permanece condicionado à autoridade efetiva, com EMPLOYEE e MANAGER reservados conforme o catálogo vigente. [Sprint 17](../09-management/sprints/sprint-17.md) · [Contrato aprovado](../09-management/implementation/epics/EPIC-RETURN/tasks/TASK-RETURN-001-resolve-return-state-contract.md).

## Autoridade e transação

O controller utiliza matchers por rota, `@PreAuthorize`, CSRF e `CorrelationContext`. A identidade do ator é obtida por `CurrentActor`. O serviço revalida a mesma identidade e a autoridade da ação após adquirir o lock de Order, antes de gravar. A correlação rastreia a requisição e pode ser compartilhada por comandos distintos.

`ReturnAdministrationService` executa em `READ COMMITTED`. A persistência exige uma transação existente e confirma esse isolamento antes do lock raiz. Retirada, recebimento e chegada excepcional compartilham o lock de Order com a fundação. Após esperar, o serviço relê o estado, a revisão e os pré-requisitos. Alteração local, diário e `AuditApi` participam da mesma transação.

A releitura de `CurrentActor` verifica o contexto corrente da requisição. O adapter existente lê o `SecurityContext` e não consulta novamente as concessões persistidas durante uma requisição que já aguardava o lock. A evidência pós-lock cobre mudança de contexto ou identidade. O risco de revogação persistida durante a requisição permanece no limite já registrado para Order.

## Comandos e leitura

Todas as rotas estão sob `/api/v1/admin/orders/{orderId}` e as respostas usam `Cache-Control: no-store`.

| Método e sufixo | Permissão |
| --- | --- |
| GET `/returns/{returnId}` | `RETURN_READ_ADMIN` |
| GET `/return-operations?after={sequence}` | `RETURN_READ_ADMIN` |
| POST `/returns/{returnId}/review` | `RETURN_REVIEW` |
| POST `/returns/{returnId}/authorization` | `RETURN_AUTHORIZE` |
| POST `/returns/{returnId}/items/{itemId}/receipt` | `RETURN_RECEIVE` |
| POST `/returns/{returnId}/items/{itemId}/inspection` | `RETURN_INSPECT` |
| POST `/returns/{returnId}/items/{itemId}/resolution` | `RETURN_RESOLVE` |
| POST `/return-arrivals` | `RETURN_REPORT_ARRIVAL` |

O comando contém `commandId`, `expectedRevision`, `evidenceId` e `reason` nas ações aplicáveis abaixo. A revisão contém `transitions` e `operations`, que correspondem às últimas sequências persistidas para o Order. Inspeção e resolução também exigem `result` e `prerequisiteId`. As demais ações rejeitam esses campos quando incompatíveis. Na chegada excepcional, o corpo informa `returnId` e `itemId` quando o vínculo é confirmado, além de `link`. O backend verifica esse vínculo com o Order e com a linha real. Ator, estado, quantidade e instante são derivados pelo servidor. Campos desconhecidos são rejeitados.

`reason` registra uma razão factual curta, obrigatória na análise, na chegada excepcional e na inspeção ou resolução em `HOLD_FOR_EVALUATION`. O campo aceita de 1 a 280 caracteres, sem conteúdo em branco, caracteres de controle ou espaços nas bordas. A referência de evidência complementa esse motivo. O motivo fica no comando e na coluna correspondente do diário imutável, acessível pela leitura administrativa e sujeito ao replay exato. Os metadados da auditoria global mantêm referências e estados, com o texto operacional restrito ao diário da Return. A entrada deve descrever o fato operacional com os dados mínimos necessários.

O GET de Return apresenta o agregado, sua revisão e os fatos correntes por linha. O histórico usa cursor de sequência, com até 100 registros por página e `nextCursor`. Erro de entrada retorna 400, falta de autoridade 403, associação ou recurso ausente 404 e conflito de estado, revisão ou identidade do comando 409. Ausência de autenticação segue o handler 401 existente.

## Fatos e guardas

| Ação | Guarda e registro |
| --- | --- |
| Análise | Só antes do recebimento. Preserva compromissos. Registra motivo factual e referência de evidência. O comando administrativo usa `startReview`, cujo replay pertence ao diário administrativo. O método legado `review` da fundação preserva seu contrato anterior. |
| Autorização | Recalcula elegibilidade sob lock e compromete as linhas ativas em uma unidade. Exige alguma linha ainda solicitada. |
| Recebimento | Exige a linha inteira ativa em `AWAITING_RETURN` e evidência de recebimento registrada pelo ator autorizado. Persiste `RECEIVED` e fato único da linha. As demais linhas conservam os próprios estados. |
| Inspeção | Exige o recebimento persistido da mesma linha como pré-requisito. Registra `SELLABLE`, `NOT_SELLABLE` ou `HOLD_FOR_EVALUATION`. Uma inspeção em avaliação pode receber nova avaliação append-only. Uma inspeção estável conserva seu fato. |
| Resolução | Exige a inspeção corrente da mesma linha. `REFUND_DUE` requer avaliação física estável e constitui uma obrigação local durável. `HOLD_FOR_EVALUATION` preserva o motivo e pode ser reavaliado com nova precondição. Uma resolução estável exige um fluxo compensatório próprio para eventual correção. |
| Chegada excepcional | Registra `CONFIRMED`, `UNCERTAIN` ou `UNMATCHED`. O vínculo confirmado exige linha em solicitação ou retirada. Linha autorizada ativa usa o recebimento formal. A chegada conserva estados e totais e fica visível no histórico. |

Inspeção sem resolução aprovada aparece em avaliação. Após nova inspeção, uma resolução ligada à inspeção anterior continua histórica e não é apresentada como resolução corrente. Pedido de troca sem a coordenação própria de aceite, variante e reserva continua em avaliação. A resolução local suportada nesta Task usa `REFUND_DUE` e `HOLD_FOR_EVALUATION`. A coordenação de Exchange, os efeitos e a publicação seguem Return005 e Exchange001.

A guarda de ausência física da fundação consulta também os registros persistidos de chegada excepcional. Vínculo confirmado impede a ausência da linha, inclusive quando ela já foi retirada. Vínculo incerto impede inferir ausência no processo informado ou no Order quando o processo é desconhecido. `UNMATCHED` registra a ausência de vínculo sem atribuir o fato a outra linha. A chegada posterior a um encerramento já válido preserva o encerramento. Regularização física e resolução de vínculo têm escopos próprios.

## Repetição, integridade e efeitos

O diário `orders.return_admin_operation` é append-only. Ele registra o comando validado, ator, correlação, instante de banco e revisão resultante. O mesmo `commandId`, comando e ator retornam o mesmo fato original, mesmo após progresso posterior. Conteúdo ou ator divergente gera conflito. A revisão é conferida para um comando novo. Duas Orders com o mesmo ID disputam a unicidade no banco e a transação perdedora é revertida com conflito.

FKs compostas ligam o diário ao processo, à linha e ao pré-requisito do tipo correto na mesma linha. Checks delimitam os campos e resultados por ação. O índice único garante um recebimento por linha. Auditoria canônica preserva autor, ação, estados anterior e novo, correlação e referência de evidência com metadados permitidos. A tabela do diário mantém a causalidade dos fatos para os consumidores futuros.

Esta entrega termina nos fatos administrativos locais. A evidência de testes compara os snapshots das tabelas Catalog, Payment, Messaging e Registry antes e depois da operação, incluindo o estado original do Order. A originação e execução de efeitos pertencem aos respectivos consumidores. [Fundação](return-foundation-contract.md) · [ADR-003](adr/ADR-003-return-exchange-and-stock-semantics.md) · [Matriz de publicação](event-publication-decisions.md).
