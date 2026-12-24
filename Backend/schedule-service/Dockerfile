FROM node:24-bookworm-slim AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci --omit=dev --no-audit --no-fund
COPY eureka.js rabbit.js server.js ./
# Seule la connexion PostgreSQL fournie au démarrage est utilisée dans Docker.
RUN --mount=type=bind,source=db.js,target=/sources/db.js \
    sed 's/^const databaseUrl = .*/const databaseUrl = process.env.DATABASE_URL;/' /sources/db.js > db.js

FROM node:24-bookworm-slim
WORKDIR /app
COPY --from=build /app/ ./
ENV NODE_ENV=production \
    TZ=Africa/Tunis \
    PORT=8080 \
    RABBITMQ_HOST=rabbitmq \
    EUREKA_HOST=eureka-server \
    EUREKA_PORTS=8761 \
    EUREKA_INSTANCE_HOSTNAME=schedule-service
USER node
EXPOSE 8080
CMD ["node", "server.js"]
