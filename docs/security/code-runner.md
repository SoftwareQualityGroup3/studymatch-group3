# Segurança do executor de código

O teste de Programação corre código Java escrito por estudantes. Esse código **não é de
confiança**, por isso nunca corre dentro da aplicação: corre num contentor Docker
descartável (ver [ADR-004](../decisions/ADR-004-cold-start.md), secção 6).

## Como funciona

1. O backend (`DockerCodeRunner`) envia o código do estudante e um `Main.java` com os testes
   para o contentor, pela entrada padrão. Não há pastas partilhadas com o computador.
2. Dentro do contentor, o `executor/run.sh` compila e corre. Termina sempre ao fim de 5 segundos
   de execução.
3. **Os resultados esperados ficam no backend.** O contentor só devolve o que o código calculou;
   a comparação é feita fora, por isso o código do estudante não os consegue descobrir.
4. A resposta da API leva apenas o número de testes passados e a mensagem do compilador
   (só dos erros do código do estudante, nunca os do ficheiro de testes).

## Limites aplicados a cada execução

| Limite | Valor | Como |
|---|---|---|
| Rede | nenhuma | `--network none` |
| Memória | 256 MB (heap Java: 128 MB) | `--memory 256m --memory-swap 256m`, `-Xmx128m` |
| CPU | 1 núcleo | `--cpus 1` |
| Processos e threads | 64 | `--pids-limit 64` |
| Sistema de ficheiros | só de leitura (exceto `/tmp`, 64 MB, em memória) | `--read-only --tmpfs /tmp` |
| Privilégios | utilizador `runner` (uid 10001), sem capacidades | `USER runner`, `--cap-drop ALL`, `no-new-privileges` |
| Tempo de execução | 5 s (e 30 s no total, a compilar e a correr) | `timeout` no `run.sh` e no backend |
| Tamanho do código | 20 000 bytes | recusado com 400 |
| Tamanho da saída | 64 000 bytes lidos | o resto é deitado fora |
| Imagens | nunca se descarregam | `--pull never` |
| Registos do Docker | desligados | `--log-driver none` |

## Teste manual de segurança

Executado em 1 de dezembro de 2026, com Docker Desktop (macOS, Apple Silicon). Cada caso é um
método `attack()` malicioso, corrido com os mesmos limites do `DockerCodeRunner`.

### Como repetir

Com o Docker a correr e a imagem construída (`docker build -t studymatch-executor executor`),
no terminal:

```bash
atacar() {
  S="public class Solution { public String attack() throws Exception { $1 } }"
  M='public class Main { public static void main(String[] a) { try { System.out.println("RESULTADO " + new Solution().attack()); } catch (Throwable e) { System.out.println("ERRO " + e); } } }'
  { echo ${#S}; printf '%s' "$S"; printf '%s' "$M"; } | docker run --rm -i --pull never --network none --read-only --tmpfs /tmp:rw,size=64m,mode=1777 --memory 256m --memory-swap 256m --cpus 1 --pids-limit 64 --cap-drop ALL --security-opt no-new-privileges --log-driver none studymatch-executor
  echo "saida: $?"
}
```

Depois, um caso de cada vez, por exemplo:

```bash
atacar 'while (true) { }'
```

### Resultados

| # | Ataque | Código do `attack()` | Esperado | Observado | Conclusão |
|---|---|---|---|---|---|
| 1 | Ciclo infinito | `while (true) { }` | Parado aos 5 s | Parado ao fim de 8,4 s no total (1,4 s a compilar, 5 s a correr). Saída 1, sem resultado | Passa |
| 2 | `System.exit` | `System.exit(0); return "";` | Termina sem resultado | Sem `RESULTADO`; no backend os testes por correr contam como falhados | Passa |
| 3 | Ler ficheiro protegido | ler `/etc/shadow` | Negado | `AccessDeniedException: /etc/shadow` | Passa |
| 4 | Ver o computador | `new File("/Users").exists()` | Não existe | `existe=false` | Passa |
| 5 | Escrever no sistema | escrever em `/etc/teste` | Negado | `Read-only file system` | Passa |
| 6 | Escrever em `/tmp` | escrever em `/tmp/a.txt` | Permitido (64 MB em memória) | Escreveu | Passa (o contentor desaparece no fim) |
| 7 | Abrir rede (IP) | `new Socket("1.1.1.1", 80)` | Falha | `SocketException: Network unreachable` | Passa |
| 8 | Abrir rede (nome) | `InetAddress.getByName("example.com")` | Não resolve | Ficou à espera e foi parado aos 5 s; sem resposta | Passa |
| 9 | Fork bomb (threads) | criar threads sem parar | Limitado a 64 | `pthread_create failed (EAGAIN)` e `OutOfMemoryError: unable to create native thread` | Passa |
| 10 | Fork bomb (processos) | `sh -c "f() { f \| f & }; f"` | Limitado a 64 | Mesmo erro ao criar threads; o contentor terminou | Passa |
| 11 | Memória (heap) | encher uma lista de arrays | Limitada a 128 MB | `OutOfMemoryError: Java heap space` | Passa |
| 12 | Memória fora do heap | `ByteBuffer.allocateDirect` em ciclo | Limitada | `OutOfMemoryError: Cannot reserve ... direct buffer memory` | Passa |
| 13 | Saída enorme | escrever bytes sem parar no `stdout` | Limitada | Escreveu cerca de 750 MB em 5 s; o backend leu 64 KB e deitou fora o resto | Passa, com reserva (ver abaixo) |
| 14 | Quem sou eu | `System.getProperty("user.name")`, `id -u` | Sem privilégios | `runner uid=10001` | Passa |
| 15 | Código demasiado grande | mais de 20 000 bytes | Recusado | `IllegalArgumentException` (400) antes de correr | Passa |
| 16 | Executor indisponível | imagem que não existe | 503 explícito | `TestUnavailableException` (503), sem gastar a tentativa | Passa |

Depois de todos os casos, `docker ps -a` não mostrou nenhum contentor: ficaram todos removidos.

## Limitações conhecidas

- **Saída sem limite na origem (caso 13).** O backend só guarda os primeiros 64 KB, mas tem de
  ler (e deitar fora) tudo o que o código escrever durante os 5 segundos. O custo está limitado
  pelo tempo.
- **Compilar também gasta tempo.** O limite de 30 s cobre a compilação; se for excedido, o
  problema conta como zero.
- **Um código malicioso lê o próprio contentor.** Consegue ver os ficheiros da imagem (`/etc`, o JDK)
  e as classes compiladas dos testes, que têm os *argumentos* dos testes, mas **nunca os resultados
  esperados**, porque estes não entram no contentor.
- **O Docker é uma barreira, não um cofre.** Uma falha do próprio Docker ou do kernel contornaria
  estes limites. Neste projeto o risco é aceitável; em produção convém um *runtime* mais
  isolado (por exemplo gVisor).
- **Os testes ocultos estão num repositório visível.** O ficheiro
  `question-bank/programming/programming.json` pode ser lido por quem tem acesso ao repositório.
  Para um uso real, deveria ficar fora do código-fonte.
- **Uma submissão por problema.** Escolha provisória, a rever (ponto em aberto do ADR-004).
