# Stage 1: Build the React application
FROM node:22-alpine AS build
WORKDIR /app

# Install deps separately for Docker layer cache efficiency
COPY package*.json ./
RUN npm ci --silent

# Build production bundle
COPY . .
ARG VITE_BACKEND_URL=http://localhost:8080
RUN npm run build

# Stage 2: Serve with Nginx (tiny alpine image)
FROM nginx:alpine

# Remove default nginx page
RUN rm -rf /usr/share/nginx/html/*

COPY --from=build /app/dist /usr/share/nginx/html

COPY nginx.conf /etc/nginx/conf.d/default.conf

EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
