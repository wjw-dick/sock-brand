# web-admin：Vite 构建 → nginx 静态
# 构建上下文为项目根目录；产物 base 为 /admin/，由 deploy/nginx/default.conf 反向代理。

FROM node:20-alpine AS build
WORKDIR /app

COPY web-admin/package*.json ./
RUN npm install --no-audit --no-fund

COPY web-admin/ ./
RUN npm run build -- --base=/admin/

FROM nginx:1.27-alpine
COPY deploy/web-admin/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
