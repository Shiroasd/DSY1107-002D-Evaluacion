FROM node:20-bookworm-slim AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY angular.json tsconfig*.json ./
COPY src ./src
COPY tests ./tests
ENV NG_CLI_ANALYTICS=false
RUN npm test && npm run build

FROM ghcr.io/nginx/nginx-unprivileged:1.30.8-alpine3.24-slim@sha256:bb9e3d088ffe714630d4b7bc8f76dd27dd905b24c4436819069555db5fd81e00
USER root
RUN apk upgrade --no-cache libcrypto3 libssl3
USER 101
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/retail-inventory-spa/browser/ /usr/share/nginx/html/
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=4s CMD wget -q -O /dev/null http://127.0.0.1:8080/healthz || exit 1
