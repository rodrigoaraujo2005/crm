# ---------------------------------------------------------------------------
# Frontend — Angular servido por nginx
# Build multi-stage: compila com Node, serve estáticos numa imagem nginx slim
# rodando como usuário não-root na porta 8080.
# ---------------------------------------------------------------------------

# --- Stage 1: build --------------------------------------------------------
FROM node:22-alpine AS build
WORKDIR /build

# Camada de dependências separada: só reinstala quando o lockfile muda.
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund

COPY . .
RUN npm run build -- --configuration production

# --- Stage 2: runtime ------------------------------------------------------
FROM nginx:alpine AS runtime

# O build do Angular 22 (@angular/build:application) gera dist/<projeto>/browser
COPY --from=build /build/dist/frontend/browser /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY security-headers.conf /etc/nginx/snippets/security-headers.conf

# Segurança: nginx roda como usuário não-root (a imagem oficial já traz o usuário `nginx`).
# Como não-root, o master não pode escrever em /run nem na diretiva `user`, então:
#  - remove a diretiva `user` (só faz sentido rodando como root);
#  - move o pidfile para /tmp, que é gravável;
#  - transfere a posse dos diretórios de cache/temp usados em runtime.
RUN sed -i '/^user /d' /etc/nginx/nginx.conf \
    && sed -i 's#^pid .*#pid /tmp/nginx.pid;#' /etc/nginx/nginx.conf \
    && chown -R nginx:nginx /usr/share/nginx/html /var/cache/nginx /etc/nginx/conf.d

# Obs.: `nginx -t` não roda no build — o `proxy_pass` aponta para o host `backend`, que só
# existe na rede do Compose em runtime. A validação acontece no start do container.

USER nginx
EXPOSE 8080

HEALTHCHECK --interval=15s --timeout=5s --start-period=10s --retries=5 \
    CMD wget -qO- http://127.0.0.1:8080/healthz || exit 1

CMD ["nginx", "-g", "daemon off;"]
