# syntax=docker/dockerfile:1
#
# Uma única receita para os 6 microsserviços Quarkus.
#   docker build --build-arg SERVICO=catalogo -t pedal-catalogo ./services
#
# Estágio 1 (build) compila todo o reator Maven uma vez; o BuildKit reaproveita esse
# estágio para todos os serviços, porque ele não depende do ARG SERVICO.
# Estágio 2 (runtime) leva só o JRE e o app de um serviço, sem Maven nem código-fonte.

FROM maven:3.10.0-eclipse-temurin-27 AS build
WORKDIR /build

# Primeiro só os poms: a camada de dependências fica em cache enquanto eles não mudam.
COPY pom.xml checkstyle.xml ./
COPY comum/pom.xml comum/
COPY catalogo/pom.xml catalogo/
COPY clientes/pom.xml clientes/
COPY orcamentos/pom.xml orcamentos/
COPY agenda/pom.xml agenda/
COPY ordens/pom.xml ordens/
COPY estoque/pom.xml estoque/
RUN --mount=type=cache,target=/root/.m2,sharing=locked \
    mvn -B -ntp -q dependency:go-offline -DexcludeGroupIds=br.com.pedaldebairro

COPY . .
# Os testes, a cobertura e o Checkstyle rodam no job de CI "backend"; aqui só empacotamos.
RUN --mount=type=cache,target=/root/.m2,sharing=locked \
    mvn -B -ntp -q package -DskipTests -Dcheckstyle.skip -Djacoco.skip


FROM eclipse-temurin:21-jre-alpine AS runtime
ARG SERVICO
LABEL org.opencontainers.image.title="pedal-${SERVICO}" \
      org.opencontainers.image.description="Microsserviço ${SERVICO} da Pedal de Bairro" \
      org.opencontainers.image.source="https://github.com/andrecpe/arquitetura-servidores-dados"

# Usuário sem privilégios: o processo nunca roda como root.
RUN addgroup -S -g 10001 app && adduser -S -D -H -u 10001 -G app app
WORKDIR /app

# Layout "fast-jar" do Quarkus: dependências e app em pastas separadas.
COPY --from=build --chown=10001:10001 /build/${SERVICO}/target/quarkus-app/lib/ ./lib/
COPY --from=build --chown=10001:10001 /build/${SERVICO}/target/quarkus-app/*.jar ./
COPY --from=build --chown=10001:10001 /build/${SERVICO}/target/quarkus-app/app/ ./app/
COPY --from=build --chown=10001:10001 /build/${SERVICO}/target/quarkus-app/quarkus/ ./quarkus/

USER 10001
EXPOSE 8080

# A JVM respeita o limite de memória do container (deploy.resources no Compose).
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -XX:+ExitOnOutOfMemoryError -Djava.util.logging.manager=org.jboss.logmanager.LogManager"

HEALTHCHECK --interval=10s --timeout=3s --start-period=20s --retries=5 \
  CMD ["wget", "-q", "-O", "/dev/null", "http://127.0.0.1:8080/q/health/ready"]

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar quarkus-run.jar"]
