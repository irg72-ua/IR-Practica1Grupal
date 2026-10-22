# Imagen del frontend SI-12 (research R15).
# Etapa 1: compila la SPA con Node 24.
FROM node:24-alpine AS compilacion
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --no-fund --no-audit
COPY . .
RUN npm run build

# Etapa 2: nginx sirve dist/ y reenvía /api al backend.
FROM nginx:stable-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=compilacion /app/dist /usr/share/nginx/html
