# Evidência de participação por membro

Dados recolhidos a 6 de dezembro de 2026 através da API do GitHub (`gh api`), sobre o repositório `SoftwareQualityGroup3/studymatch-group3`.

## Resumo

| Membro | Utilizador | Issues atribuídas | PRs integradas | PRs integradas no Sprint 3 | Reviews feitas | Commits na `main` |
| --- | --- | --- | --- | --- | --- | --- |
| Alexandre | `yAleex` | 25 | 22 | 10 | 35 | 86 |
| Guilherme | `guiribeiro50` | 24 | 24 | 11 | 35 | 71 |
| João | `Joaopedrodd` | 23 | 23 | 10 | 33 | 90 |
| Ricardo | `RicardoSilva-52363` | 25 | 26 | 14 | 24 | 85 |

## Reviews

| Membro | Aprovações | Alterações pedidas | Comentários e descartadas |
| --- | --- | --- | --- |
| Alexandre | 28 | 5 | 2 |
| Guilherme | 27 | 8 | 0 |
| João | 20 | 12 | 1 |
| Ricardo | 21 | 2 | 1 |

93 das 95 PRs integradas foram aprovadas por um membro que não o autor. As duas exceções são a #48 (de Alexandre, integrada por Guilherme) e a #57 (de Guilherme, integrada pelo próprio), ambas de 10 de outubro de 2026, no Sprint 1. Os pedidos de alterações mostram revisões substantivas, e não apenas aprovações.

## Como foi contado

- **Issues:** issues (sem PRs) com o membro como assignee, em todos os Sprints.
- **PRs integradas:** PRs com `merged_at` preenchido, por autor. Total: 95. "Sprint 3" são as PRs criadas desde 20 de outubro de 2026.
- **Reviews:** todas as reviews feitas por cada membro nas 95 PRs integradas.
- **Commits na `main`:** commits em que o membro é o autor. Inclui os commits de merge, por isso o valor não mede só trabalho de código. Para a participação em código, as PRs são a medida mais fiável.

## Desvios ao processo

- Algumas branches do Sprint 3 usam `s3-NN` e não o número da issue (por exemplo `feature/s3-36-melhoria-2`), e uma do Sprint 2 usa o nome automático `guiribeiro50-patch-1`. Já estavam integradas quando o desvio foi detetado; as branches seguintes seguem `<tipo>/<issue-id>-...`.

## Método de merge

A Definition of Done e o `CONTRIBUTING.md` indicam "Squash and merge", mas a prática até aqui foi o merge commit: 94 das 95 PRs integradas têm um commit de merge com dois pais, e só a #48 foi integrada com um único commit. A equipa tem de decidir se a regra se mantém ou se passa a refletir a prática.

## Como repetir

```bash
gh api "repos/SoftwareQualityGroup3/studymatch-group3/pulls?state=all&per_page=100" --paginate \
  --jq '.[] | select(.merged_at != null) | .user.login' | sort | uniq -c
gh api "repos/SoftwareQualityGroup3/studymatch-group3/pulls/<N>/reviews" --jq '.[] | "\(.user.login) \(.state)"'
```
