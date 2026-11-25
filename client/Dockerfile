FROM nginx:1.27-alpine
# API_URL is where nginx forwards /api/* (the Spring Boot container)
ENV API_URL=http://app:8080
COPY nginx.conf.template /etc/nginx/templates/default.conf.template
COPY public /usr/share/nginx/html
EXPOSE 80
