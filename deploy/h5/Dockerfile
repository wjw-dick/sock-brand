# h5：Vite 构建 → nginx 静态（挂载在 /h5/ 子路径）
# 构建上下文为项目根目录；若 H5 工程不是 Vite，请调整构建命令与产物目录。

FROM node:20-alpine AS build
WORKDIR /app

COPY h5/package*.json ./
RUN npm install --no-audit --no-fund

COPY h5/ ./
RUN npm run build -- --base=/h5/

FROM nginx:1.27-alpine
COPY deploy/h5/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
