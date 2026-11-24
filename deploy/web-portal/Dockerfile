# web-portal：Vite 构建 → nginx 静态（站点根路径）
# 构建上下文为项目根目录。

FROM node:20-alpine AS build
WORKDIR /app

COPY web-portal/package*.json ./
RUN npm install --no-audit --no-fund

COPY web-portal/ ./
RUN npm run build

FROM nginx:1.27-alpine
COPY deploy/web-portal/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
