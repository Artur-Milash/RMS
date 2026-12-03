FROM nginx:1.27-alpine
ENV API_URL=http://api-gateway
COPY nginx.conf.template /etc/nginx/templates/default.conf.template
COPY public /usr/share/nginx/html
EXPOSE 80
