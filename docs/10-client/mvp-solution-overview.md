# Spacefit MVP — Visão da solução para apresentação ao cliente

## O que o sistema oferecerá

O MVP é uma plataforma para loja online de vestuário na qual a proprietária administra diretamente o fulfillment. Depois da aprovação do pagamento, o pedido passa por preparação, envio e confirmação da entrega. O cliente acompanha esses estados pela aplicação.

Antes do envio, o cliente pode cancelar o pedido inteiro. Depois do envio, o atendimento pós-venda utiliza uma Return separada, contendo exatamente os itens e quantidades envolvidos. O sistema preserva o Order original em vez de reescrever seu histórico.

## Devoluções e trocas

O cliente poderá solicitar uma Return dentro do fluxo aplicável. O owner coordena diretamente com o cliente a logística física, registra o recebimento, inspeciona cada item e registra sua resolução. No MVP, o Spacefit não gera etiquetas de devolução, contrata transportadoras nem rastreia o transporte reverso.

Um item inspecionado e considerado vendável poderá retornar ao estoque vendável; um item não vendável não retornará. Trocas exigem aceitação explícita do owner e disponibilidade da variante substituta. O MVP oferece trocas equivalentes, normalmente por outro tamanho ou cor do mesmo produto e quantidade, sem ajuste financeiro.

## Refunds

Refunds são obrigações financeiras separadas, cada uma com seu próprio histórico de processamento. O sistema nunca informa ao cliente que um Refund foi concluído antes da confirmação autoritativa. Falhas, saldo insuficiente no provedor ou resultados incertos permanecem visíveis e recuperáveis, em vez de desaparecerem.

A segurança financeira inclui proteção contra Refund duplicado, over-refund, operações concorrentes e retries inseguros. O mecanismo de Refund não poderá ser liberado em produção antes da conclusão da ordem obrigatória de segurança e validação adversarial.

## Acordo de entrega

O Spacefit não calcula nem cobra automaticamente o custo da entrega. Para qualquer pedido `DELIVERY`, o cliente é claramente informado antes da compra de que a loja entrará em contato depois para combinar as condições e eventual custo. O aceite é registrado para aquela compra. A redação pública definitiva está sujeita à validação jurídica.

## Recuperação de conta

Usuários poderão solicitar um código temporário de recuperação por e-mail sem que a resposta pública revele se a conta existe. Os códigos expiram, são de uso único e possuem proteção contra adivinhação, replay e excesso de solicitações. Os parâmetros exatos de segurança serão escolhidos depois da análise técnica e de segurança.

## Limites importantes

O MVP não inclui logística reversa automatizada, tickets/códigos de retirada, precificação de entrega, cancelamento parcial pré-envio, diferenças financeiras em trocas, retries financeiros automáticos ou gestão completa de disputas de chargeback.

## Antes da produção

O projeto ainda exige alinhamento da implementação, evidências de testes de segurança, validação em staging isolado e revisão jurídica de políticas, avisos de checkout, privacidade/retenção e limites contratuais. Esses controles não impedem desenvolvimento técnico ou demonstração em ambientes não produtivos autorizados.
