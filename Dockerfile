# syntax=docker/dockerfile:1

# ---------- build: compila o jar com o Gradle Wrapper ----------
FROM eclipse-temurin:23-jdk AS build
WORKDIR /workspace

# Arquivos de build primeiro: mudanças só no código não invalidam esta camada.
COPY gradlew settings.gradle build.gradle gradle.properties ./
COPY gradle gradle
COPY simplified-payment-ai-core/build.gradle simplified-payment-ai-core/
COPY simplified-payment-ai-app/build.gradle simplified-payment-ai-app/
COPY simplified-payment-ai-core/src simplified-payment-ai-core/src
COPY simplified-payment-ai-app/src simplified-payment-ai-app/src

# Os testes rodam no CI/local (os de integração precisam de Docker via Testcontainers).
RUN --mount=type=cache,target=/root/.gradle \
    ./gradlew --no-daemon :simplified-payment-ai-app:bootJar -x test \
 && java -Djarmode=tools -jar simplified-payment-ai-app/build/libs/app.jar \
         extract --layers --destination /workspace/extracted

# ---------- runtime: apenas JRE, usuário sem privilégios ----------
FROM eclipse-temurin:23-jre
RUN groupadd --system spai && useradd --system --gid spai spai
WORKDIR /app

# Camadas da menos para a mais volátil: dependências quase nunca mudam e ficam em cache.
COPY --from=build /workspace/extracted/dependencies/ ./
COPY --from=build /workspace/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/extracted/application/ ./

USER spai
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
