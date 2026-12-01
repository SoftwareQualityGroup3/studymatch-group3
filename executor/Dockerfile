# Imagem mínima só com o JDK 21 (a mesma versão do projeto)
FROM eclipse-temurin:21-jdk-alpine

# utilizador sem privilégios: o código do estudante nunca corre como root
RUN adduser -D -u 10001 runner

# o script só pode ser lido e executado, não alterado
COPY --chmod=0555 run.sh /usr/local/bin/run.sh

USER runner
WORKDIR /tmp
ENTRYPOINT ["/usr/local/bin/run.sh"]
