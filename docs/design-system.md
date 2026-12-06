# Design system do StudyMatch

Guia do aspeto visual da aplicação (frontend). Todas as páginas usam os tokens e os componentes descritos aqui, em vez de valores soltos.

## Onde está

| O quê | Ficheiro |
|---|---|
| Tokens (cores, tipografia, espaçamento, forma, layout) | `frontend/src/styles/tokens.css` |
| Estilos base (botões, campos, tabelas, cartões, selos, alertas) | `frontend/src/styles/base.css` |
| Layout (cabeçalho, menu, contentor, rodapé, responsivo) | `frontend/src/styles/layout.css` |
| Componentes reutilizáveis | `frontend/src/components/` |

Os três ficheiros CSS são importados em `frontend/src/main.jsx`, por esta ordem: tokens, base, layout.

## Regra importante: sem estilos inline

O servidor de pré-visualização define `style-src 'self'` (S3-37, `vite.config.js`). Por isso não se usa `style={{...}}` nem `<style>` no código: todo o CSS fica em ficheiros `.css`, e variações (por exemplo, a cor de um selo) fazem-se com classes.

## Tokens

### Cores

| Token | Valor | Uso |
|---|---|---|
| `--color-primary` | `#1d4ed8` | Botões principais, ligações, página atual no menu |
| `--color-primary-hover` | `#1e40af` | Estado hover da cor principal |
| `--color-primary-contrast` | `#ffffff` | Texto sobre a cor principal |
| `--color-text` | `#1f2937` | Texto principal |
| `--color-text-muted` | `#4b5563` | Texto secundário |
| `--color-bg` | `#f3f4f6` | Fundo da página |
| `--color-surface` | `#ffffff` | Cartões, cabeçalho, tabelas, campos |
| `--color-border` | `#d1d5db` | Bordas |
| `--color-success` / `--color-success-bg` | `#166534` / `#dcfce7` | Sucesso |
| `--color-warning` / `--color-warning-bg` | `#854d0e` / `#fef9c3` | Aviso |
| `--color-danger` / `--color-danger-bg` | `#991b1b` / `#fee2e2` | Erro |
| `--color-info` / `--color-info-bg` | `#1e40af` / `#dbeafe` | Informação |
| `--color-focus` | `#b45309` | Anel de foco do teclado |

### Tipografia

| Token | Valor |
|---|---|
| `--font-family` | `system-ui, -apple-system, 'Segoe UI', Roboto, Arial, sans-serif` |
| `--font-mono` | `ui-monospace, SFMono-Regular, Menlo, Consolas, monospace` |
| `--font-size-sm` / `base` / `lg` / `xl` / `2xl` | 0,875 / 1 / 1,25 / 1,5 / 1,875 rem |
| `--font-weight-normal` / `--font-weight-bold` | 400 / 600 |
| `--line-height` | 1,5 |

### Espaçamento (escala de 4 px)

`--space-1` 0,25 rem · `--space-2` 0,5 · `--space-3` 0,75 · `--space-4` 1 · `--space-5` 1,5 · `--space-6` 2 · `--space-7` 3.

### Forma e layout

| Token | Valor |
|---|---|
| `--radius-sm` / `--radius-md` / `--radius-pill` | 4 px / 8 px / 999 px |
| `--shadow-sm` / `--shadow-md` | sombras leve e média |
| `--container-max` | 64 rem (largura máxima do conteúdo) |
| `--header-height` | 3,5 rem |

## Estilos base

- **Botões:** `button` e `.button` (principal). Variantes: `.button--secondary` (contorno) e `.button--danger`.
- **Campos:** `input`, `select` e `textarea` usam a largura toda até 28 rem; `aria-invalid="true"` põe a borda em vermelho.
- **Tabelas:** `table`, `th` e `td` com bordas finas e cabeçalho a negrito.
- **Cartões:** `.card`.
- **Selos:** `.badge` com `--success`, `--warning`, `--danger` ou `--info`.
- **Alertas:** `.alert` com `--success`, `--warning` ou `--danger`.

## Componentes reutilizáveis

| Componente | Para quê |
|---|---|
| `SourceBadge` | Selo com a origem de uma pontuação: Notas, Teste de nível ou Notas e teste |
| `BusIndicator` | Resiliência de uma competência (verde, amarelo, vermelho), sempre com texto |
| `HelpMap` | Mapa de ajuda de um grupo: quem ajuda quem, competência e pontos |
| `GroupCard` | Cartão de um grupo gerado (composição, contributos para J, mapa de ajuda, resiliência, razões) |
| `RadarChart` | Gráfico de radar em SVG puro para as 4 competências, usado no perfil do estudante e nos cartões de grupo. Uma competência sem dados fica sem ponto e com o texto "sem dados" |~~~~~~~~

Os textos das competências e das origens estão em `components/labels.js`.

## Layout

- Cabeçalho com logótipo (texto, não é ligação), menu do papel, utilizador e botão "Terminar sessão".
- A ligação da página atual leva a classe `active` (do `NavLink`): negrito, cor principal e sublinhado, nunca só a cor.
- O conteúdo fica num contentor central (`.container`) e o rodapé fica sempre em baixo.

## Responsivo

O CSS é pensado para telemóvel e só se acrescenta para ecrãs maiores. A largura mínima suportada é **360 px**.

| Ponto de quebra | Largura | O que muda |
|---|---|---|
| Telemóvel | até 639 px | Utilizador numa linha própria, botões com 2,75 rem de altura mínima, títulos mais pequenos |
| Tablet | a partir de 640 px | Mais espaço lateral no contentor |
| Desktop | a partir de 960 px | Mais espaço por cima do conteúdo |

Os pontos de quebra não são variáveis, porque o CSS não aceita variáveis em `@media`. Uma tabela que não caiba no ecrã desloca-se na horizontal dentro do conteúdo, sem alargar a página.

## Acessibilidade

- A cor nunca aparece sozinha: selos, indicadores e menu têm sempre texto ou outro sinal ao lado.
- O foco do teclado é visível em todos os elementos (`:focus-visible`).
- Contrastes verificados (WCAG 2.1, mínimo de 4,5:1 para texto e 3:1 para elementos de interface):

| Combinação | Contraste |
|---|---|
| Texto sobre o fundo / sobre a superfície | 13,34 / 14,68 |
| Texto secundário sobre a superfície / sobre o fundo | 7,56 / 6,87 |
| Ligações e cor principal sobre a superfície | 6,70 |
| Botão principal (branco sobre a cor principal) | 6,70 |
| Botão perigo (branco sobre vermelho) | 8,31 |
| Sucesso / aviso / erro / informação (texto sobre o seu fundo) | 6,49 / 6,38 / 6,80 / 7,15 |
| Anel de foco sobre a superfície / sobre o fundo | 5,02 / 4,56 |~~~~~~~~~~~~
