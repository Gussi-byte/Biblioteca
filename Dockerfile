# --- Estágio 1: Build dos estilos ---
FROM node:24-alpine AS frontend-build
WORKDIR /app

COPY package.json package-lock.json ./
RUN npm ci --ignore-scripts --no-audit --no-fund

COPY scripts/build-css.mjs ./scripts/build-css.mjs
COPY src/main/resources/static/css ./src/main/resources/static/css
# Somente recursos referenciados em url(); os bytes não são incorporados ao CSS.
# O compilador continua verificando a existência de todos os caminhos locais.
COPY src/main/resources/static/img/matriz.jpg \
    src/main/resources/static/img/galeria-recorte.svg \
    src/main/resources/static/img/galeria-fundo-busca.svg \
    src/main/resources/static/img/portal-bolhas-cantos.svg \
    ./src/main/resources/static/img/
RUN npm run build:css

# --- Estágio 2: Build Java ---
FROM eclipse-temurin:27.0.1.1_4-jdk-alpine-3.24@sha256:3ce6707ba035480069ff65d12265a8806d74fe9fd761987d183dd86362def451 AS build
WORKDIR /app
COPY scripts/docker/verificar-java.sh /usr/local/bin/verificar-java.sh
RUN sh /usr/local/bin/verificar-java.sh

# Copia configurações do Maven e baixa dependências
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -ntp dependency:go-offline

# Testes rodam no job obrigatório do CI, fora da imagem de produção.
COPY src/main ./src/main
COPY --from=frontend-build /app/src/main/resources/static/css/bundles ./src/main/resources/static/css/bundles
RUN ./mvnw -B -ntp clean package -Dmaven.test.skip=true

# --- Estágio 3: Execução ---
FROM eclipse-temurin:27.0.1.1_4-jre-alpine-3.24@sha256:51f686a5322c0b762dff27e8e94b4b6582d7e71321d3a23b1f3c53b4078aabc5
WORKDIR /app
COPY scripts/docker/verificar-java.sh /usr/local/bin/verificar-java.sh
RUN sh /usr/local/bin/verificar-java.sh

# Correções de segurança para bibliotecas já herdadas da imagem base.
RUN apk add --no-cache --upgrade \
    'brotli-libs>=1.2.1-r0' \
    'libexpat>=2.10.0-r0' \
    'busybox>=1.37.0-r32' \
    'busybox-binsh>=1.37.0-r32' \
    'ssl_client>=1.37.0-r32' \
    'libcrypto3>=3.5.10-r0' \
    'libssl3>=3.5.10-r0' \
    'openssl>=3.5.10-r0'

# Copia o JAR compilado
COPY --from=build /app/target/*.jar app.jar
COPY scripts/docker/preparar-armazenamento.sh /usr/local/bin/preparar-armazenamento.sh
COPY scripts/docker/verificar-prontidao.sh /usr/local/bin/verificar-prontidao.sh

# Cria diretório padrão para persistência de uploads
RUN mkdir -p /app/uploads /app/logs
ENV UPLOAD_DIR=/app/uploads
ENV LOG_DIR=/app/logs

# Porta interna padrão da aplicação
ENV SERVER_PORT=8080
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
