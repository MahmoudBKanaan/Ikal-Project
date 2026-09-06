FROM nginx:1.28-alpine
COPY docker/demo/nginx.conf /etc/nginx/nginx.conf
COPY IkalFoodsSPA/dist-demo /srv/public
COPY IkalMgmtSPA/dist-demo /srv/management
EXPOSE 80 81
