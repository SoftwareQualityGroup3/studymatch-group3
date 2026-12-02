#!/bin/sh
# Recebe o código pela entrada (stdin), compila e corre.
# Formato: 1.ª linha = tamanho em bytes do Solution.java;
# depois o Solution.java; o resto é o Main.java (os testes).
#
# Códigos de saída:
#   0 = correu até ao fim
#   1 = a execução falhou (exceção, tempo, memória, System.exit)
#   2 = o código do estudante não compila
#   3 = o método não tem a assinatura pedida

cd /tmp || exit 1

read -r solution_bytes
# bs=1 lê exatamente os bytes pedidos, sem comer o início do Main.java
dd bs=1 count="$solution_bytes" of=Solution.java 2>/dev/null

# os testes ficam noutra pasta, para o compilador não os encontrar
# quando compila o código do estudante
mkdir tests
cat > tests/Main.java

# 1.º compila só o código do estudante: estes erros podem ser mostrados
javac -J-Xmx128m -J-XX:+UseSerialGC -proc:none -d classes Solution.java 2>&1 || exit 2

# 2.º compila os testes: as mensagens são escondidas, porque revelariam os testes
javac -J-Xmx128m -J-XX:+UseSerialGC -proc:none -cp classes -d classes tests/Main.java >/dev/null 2>&1 || exit 3

# o estudante não precisa de ver o ficheiro dos testes
rm -r tests

# máximo de 5 segundos a executar (ADR-004)
# o código de saída é sempre 0 ou 1, para o estudante não o poder escolher
timeout -s KILL 5 java -Xmx128m -XX:+UseSerialGC -cp classes Main || exit 1
