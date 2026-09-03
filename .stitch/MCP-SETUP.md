# Google Stitch MCP — configuração para o SPACE FIT

## Estado atual

- Endpoint configurado: `https://stitch.googleapis.com/mcp`.
- Configuração do projeto: `.codex/config.toml`.
- Autenticação esperada: variável local `STITCH_API_KEY`, enviada no header `X-Goog-Api-Key`.
- A chave ainda não está presente neste computador/sessão.
- O servidor só aparecerá para novas tarefas após definir a chave, confiar no projeto e reiniciar o Codex.

## Ativar no Codex Desktop no Windows

1. No Stitch, abra a documentação/configuração de MCP e gere ou copie sua API key.
2. Feche o Codex Desktop.
3. Abra PowerShell e defina a chave somente para sua conta do Windows:

```powershell
[Environment]::SetEnvironmentVariable('STITCH_API_KEY', 'COLE_SUA_CHAVE_AQUI', 'User')
```

4. Abra novamente o Codex Desktop e este projeto.
5. Marque o projeto como confiável caso o aplicativo solicite. Configuração MCP local ao projeto só é carregada em projeto confiável.
6. Abra `Settings > MCP servers` ou digite `/mcp` e confirme que `stitch` aparece conectado.
7. Em uma nova tarefa, peça: `Liste meus projetos do Google Stitch via MCP.`

Não cole a chave em `.codex/config.toml`, Markdown, prompt, commit, screenshot ou conversa.

## Remover a chave

```powershell
[Environment]::SetEnvironmentVariable('STITCH_API_KEY', $null, 'User')
```

Depois, feche e abra o Codex novamente.

## Primeiro uso no projeto

Quando o servidor estiver conectado, use esta instrução:

```text
Use o Google Stitch MCP. Liste os projetos que eu possuo e encontre, pelo título, “SPACE FIT — E-commerce” e “SPACE FIT — Gestão”. Não crie duplicatas. Registre somente os project IDs em .stitch/metadata.json, usando .stitch/metadata.example.json como modelo. Depois liste as telas e associe pelos prefixos EC01–EC32 e GT01–GT32. Não gere nem altere telas ainda.
```

Na etapa seguinte:

```text
Use .stitch/DESIGN.md como fonte de verdade do design e .stitch/EXPORT-BATCHES.md como manifesto. Processe somente o lote solicitado. Nunca envie mais de 16 telas em uma chamada que aceite uma lista de telas. Salve HTML e screenshots em .stitch/exports/<batch-id>/ e atualize .stitch/metadata.json de forma retomável.
```

## Diagnóstico

Se `stitch` não aparecer:

1. confirme que abriu uma nova tarefa após reiniciar o aplicativo;
2. confirme que o projeto está confiável;
3. confirme no PowerShell, sem imprimir a chave:

```powershell
Test-Path Env:STITCH_API_KEY
```

4. verifique `/mcp` ou `Settings > MCP servers`;
5. se a conexão atrasar a abertura de novas tarefas, desative temporariamente o servidor alterando `enabled = false` em `.codex/config.toml`.

Se houver `401` ou `403`, a chave está ausente, inválida ou sem acesso ao projeto do Stitch. Se houver timeout durante geração, mantenha `tool_timeout_sec = 300` e tente novamente somente a tela/lote incompleto.
