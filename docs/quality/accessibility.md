# Acessibilidade do frontend (S3-44)

Auditoria e correções de acessibilidade do frontend, feitas depois do redesenho das páginas (S3-43). O objetivo é garantir que o novo visual é utilizável por todos, incluindo quem usa só o teclado ou um leitor de ecrã.

- **Data:** 6 de dezembro de 2026
- **Código medido:** `main` no commit `813d64c` (antes) e o ramo desta melhoria (depois)
- **Ferramentas:** Lighthouse 13.7.0 (categoria Acessibilidade, desktop), axe-core 4.14.1 (regras WCAG 2.0 e 2.1 níveis A e AA, mais boas práticas) e Chrome 153, sobre a aplicação compilada (`npm run build`) e servida com `npm run preview`, isto é, com a política de segurança de conteúdo estrita.

## Resumo para a demonstração

| | |
| --- | --- |
| **Antes** | Lighthouse 100 e zero violações no axe nas 11 páginas, mas a verificação manual encontrou 5 lacunas: todas as páginas com o mesmo título, sem link para saltar o menu, mudança de página não anunciada, avisos de carregamento e cronómetro invisíveis para o leitor de ecrã. |
| **Problema** | As ferramentas automáticas só cobrem uma parte dos critérios da WCAG. Quem usa o teclado tinha de percorrer o menu em cada página e quem usa leitor de ecrã não sabia que a página tinha mudado nem quanto tempo faltava no teste. |
| **Melhoria** | Título por página, link "Saltar para o conteúdo", anúncio da página nova com o foco no conteúdo, `role="status"` nos avisos de carregamento e avisos do tempo aos 60, 30 e 10 segundos. Um título fora de ordem no ecrã de Programação também foi corrigido. |
| **Depois** | Lighthouse 100 e zero violações no axe em todas as páginas e estados, incluindo o ecrã de Programação, e as 5 lacunas fechadas. Testes de 289 para 300, todos a passar. |

## 1. Como foi feita a auditoria

**Páginas.** As 11 páginas da aplicação, cada uma com o papel que a vê: login, lista de estudantes, novo estudante, perfil do estudante, teste de nível, os meus grupos, contextos, novo contexto, geração de grupos, novo utilizador e estado do sistema.

**Estados.** Além do estado normal, o axe correu com o login falhado, os formulários com erros por campo (novo estudante e novo utilizador), o teste com uma opção escolhida e o ecrã de Programação.

**Dados.** O backend foi substituído por uma API simulada com os mesmos formatos de resposta (perfil, testes, contextos, gerações com resiliência verde, amarela e vermelha), por isso os valores mostrados não são os da base de dados de demonstração.

**Verificação manual.** O Lighthouse e o axe não verificam a ordem do foco, os títulos por página nem o que um leitor de ecrã anuncia. Esses pontos foram verificados num browser real controlado por script: o título do separador, a tecla Tab e Enter, o elemento com foco e as zonas `aria-live` da página.

## 2. Pontuação inicial

| Página | Lighthouse (antes) | Violações axe (antes) |
| --- | --- | --- |
| Login | 100 | 0 |
| Lista de estudantes | 100 | 0 |
| Novo estudante | 100 | 0 |
| Perfil do estudante | 100 | 0 |
| Teste de nível (escolha múltipla) | 100 | 0 |
| Os meus grupos | 100 | 0 |
| Contextos | 100 | 0 |
| Novo contexto | 100 | 0 |
| Geração de grupos | 100 | 0 |
| Novo utilizador | 100 | 0 |
| Estado do sistema | 100 | 0 |
| Teste de nível (Programação), só axe | não medido | 1 (`heading-order`: "Exemplos" era um `h4` logo a seguir a um `h2`) |

O design system já cumpria o essencial: contraste AA, cada campo com a sua `label`, foco visível (contorno de 3 px), erros com `role="alert"`, `aria-invalid` e `aria-describedby`, o gráfico de radar com `role="img"` e um `aria-label` com todos os valores, e o indicador de resiliência sempre com texto ao lado da cor. Nada disto foi alterado.

## 3. Problemas encontrados e correções

| Critério (WCAG) | Antes | Depois |
| --- | --- | --- |
| Título da página (2.4.2, nível A) | O título do separador era sempre "StudyMatch", em todas as páginas | Cada página tem o seu título, por exemplo "Estudantes · StudyMatch" (13 páginas) |
| Saltar blocos repetidos (2.4.1, nível A) | Sem link para saltar o menu: 5 vezes Tab para chegar ao conteúdo da lista de estudantes | Link "Saltar para o conteúdo" como primeiro elemento: 1 Tab e Enter levam o foco ao conteúdo |
| Mudança de página (4.1.3, nível AA) | Nenhuma zona de aviso; o foco ficava no link clicado e o leitor de ecrã não sabia que a página mudou | Uma zona `aria-live` anuncia o nome da página nova e o foco passa para o conteúdo |
| Avisos de carregamento (4.1.3) | 13 mensagens "A carregar..." sem papel, não anunciadas | As 13 passaram a `role="status"` |
| Cronómetro do teste (4.1.3) | `role="timer"` não é anunciado (`aria-live` desligado) e o aviso do fim do tempo era só visual | Aviso por leitor de ecrã quando faltam 60, 30 e 10 segundos e quando o tempo acaba; o cronómetro continua a não ser lido a cada segundo |
| Ordem dos títulos (1.3.1, boas práticas) | Ecrã de Programação: `h4` "Exemplos" a seguir a `h2` | `h3` |

O que foi alterado no código:

- `src/a11y/pageTitles.js`: nome de cada página, para o título e para o aviso.
- `src/components/RouteAnnouncer.jsx`: ao mudar de página, põe o título certo, passa o foco para o conteúdo e anuncia o nome da página.
- `src/App.jsx` e `src/styles/base.css`: link para saltar o menu, identificador da zona principal e as classes `.skip-link` e `.sr-only`.
- `src/pages/LevelTestPage.jsx`: aviso do tempo para leitores de ecrã.
- Os 13 avisos "A carregar" e o título de "Exemplos" em `src/components/ProgrammingQuestion.jsx`.

![Link "Saltar para o conteúdo" quando recebe o foco do teclado](accessibility/skip-link.png)

## 4. Pontuação final e comparação

| Medida | Antes | Depois |
| --- | --- | --- |
| Lighthouse, páginas com 100 (11 páginas) | 11 | 11 |
| Violações axe, páginas em estado normal | 0 | 0 |
| Violações axe, estados de erro e teste | 0 | 0 |
| Violações axe, ecrã de Programação | 1 | 0 |
| Títulos de página diferentes | 1 | 13 |
| Tabs até ao conteúdo (lista de estudantes) | 5 | 1 (com Enter) |
| Zonas de aviso ao mudar de página | 0 | 1 |
| Avisos de carregamento com `role="status"` | 0 de 13 | 13 de 13 |
| Avisos de tempo para leitores de ecrã | 0 | 4 (60 s, 30 s, 10 s e fim) |
| Testes do frontend (`npm test`) | 289 | 300 |
| Build (`npm run build`) | compila | compila |

O Lighthouse e o axe dão o mesmo resultado antes e depois: o design system já tinha tudo o que eles medem. O ganho desta melhoria está nos critérios que as ferramentas automáticas não conseguem verificar, e é por isso que a comparação inclui as medições manuais.

## 5. Como repetir a medição

Frontend compilado e servido (a API do backend a correr com o perfil `demo`, passo 8 do [README](../../README.md)):

```powershell
cd frontend
npm run build
npm run preview
```

No Chrome, abrir http://localhost:4173, entrar e, para cada página, abrir as DevTools, separador Lighthouse, escolher só a categoria Acessibilidade e Analisar. Para o axe, usar a extensão "axe DevTools" ou o `axe-core` em script. Os testes automáticos novos correm com:

```powershell
npm test
```

## 6. Limitações

- **Sem leitor de ecrã real.** Os avisos foram verificados no DOM (zonas `aria-live` com o texto certo no momento certo), mas não foram ouvidos com NVDA, JAWS ou VoiceOver. Convém fazer um teste rápido com um deles antes da demonstração.
- **Só desktop.** A auditoria correu a 1280 px de largura; o modo de telemóvel (360 px) não foi auditado.
- **Dados simulados.** O conteúdo das páginas veio de uma API simulada; páginas com muitos dados reais (listas longas, contextos grandes) podem ter casos que aqui não apareceram.
- **Não auditados.** Os ecrãs de resultado do teste e de resultado da submissão de código não foram abertos pelo axe.
- **Contraste dos estados temporários.** O contraste foi verificado pelo axe nos estados listados na secção 1; um estado que só aparece com dados específicos pode escapar.
