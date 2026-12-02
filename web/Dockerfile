# syntax=docker/dockerfile:1
FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build

# 1.30 : branche stable actuelle de nginx (l'image 1.27 n'est plus reconstruite depuis avril 2025).
# Les dates sont affichées par le navigateur dans le fuseau Africa/Casablanca (base tz du navigateur) ;
# tzdata ne sert ici qu'aux horodatages des logs, en UTC.
FROM nginx:1.31-alpine
ENV TZ=UTC
RUN apk add --no-cache --upgrade tzdata
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
HEALTHCHECK --interval=10s --timeout=3s --retries=3 CMD wget -qO- http://127.0.0.1/ >/dev/null || exit 1
