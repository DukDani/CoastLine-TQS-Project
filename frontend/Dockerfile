
FROM node:22-alpine

WORKDIR /app

COPY package*.json ./

RUN npm ci

COPY . .

EXPOSE 5173

# The compose dev setup mounts a persistent /app/node_modules volume. Reinstall from
# the lockfile on startup so newly added dependencies are present in an existing volume.
CMD ["sh", "-c", "npm ci && npm run dev -- --host 0.0.0.0"]
