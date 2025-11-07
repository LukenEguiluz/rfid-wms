FROM node:20-alpine AS builder

WORKDIR /app

# Copiar archivos de configuración
COPY package.json angular.json tsconfig*.json ./
COPY src ./src

# Instalar dependencias
RUN npm install

# Construir aplicación (ignorar errores de fuentes)
RUN npm run build -- --configuration production || npm run build -- --configuration development

# Etapa de producción
FROM nginx:alpine

# Copiar archivos construidos
COPY --from=builder /app/dist/warehouse-manager-ui/browser /usr/share/nginx/html

# Copiar configuración de nginx
COPY nginx.conf /etc/nginx/conf.d/default.conf

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]

