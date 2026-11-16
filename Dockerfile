# --- Estágio 1: Build dos estilos ---
FROM node:24-alpine AS frontend-build
WORKDIR /app

COPY package.json package-lock.json ./
RUN npm ci

COPY scripts/build-css.mjs ./scripts/build-css.mjs
COPY src/main/resources/static/css ./src/main/resources/static/css
COPY src/main/resources/static/img ./src/main/resources/static/img
RUN npm run build:css

# --- Estágio 2: Build Java ---
FROM eclipse-temurin:26-jdk-alpine AS build
WORKDIR /app

# Copia configurações do Maven e baixa dependências
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B || true

# Copia o código fonte e compila o pacote (ignora testes no build da imagem)
COPY src ./src
COPY --from=frontend-build /app/src/main/resources/static/css/bundles ./src/main/resources/static/css/bundles
RUN ./mvnw clean package -DskipTests -Dmaven.test.skip=true

# --- Estágio 3: Execução ---
FROM eclipse-temurin:26-jre-alpine
WORKDIR /app

# Correções de segurança para bibliotecas já herdadas da imagem base.
RUN apk add --no-cache --upgrade \
    'brotli-libs>=1.2.1-r0' \
    'libexpat>=2.10.0-r0'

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
