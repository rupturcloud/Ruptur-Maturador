FROM nginx:alpine
COPY web/nginx.conf /etc/nginx/conf.d/default.conf
COPY web/index.html /usr/share/nginx/html/maturador/index.html
COPY AstraMaturador-v1.0.0.apk /usr/share/nginx/html/maturador/AstraMaturador-v1.0.0.apk
