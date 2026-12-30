# syntax=docker/dockerfile:1
# Local demonstration database image combining official MySQL 8.0 and official phpMyAdmin 5.2.2
# under supervisord so Docker Desktop displays 3 containers with clickable HTTP ports.
# NOTE: For local demo convenience only — production deployments should run MySQL and admin UIs separately.

FROM phpmyadmin:5.2.2 AS phpmyadmin_source

FROM mysql:8.0

# Install official Oracle Linux 9 Apache HTTPD, PHP 8.x + required phpMyAdmin extensions, and supervisord
RUN microdnf --enablerepo=ol9_appstream -y install \
        httpd \
        php \
        php-fpm \
        php-mysqlnd \
        php-mbstring \
        php-xml \
        php-gd \
        php-opcache \
        openssl \
        python3 \
        python3-pip \
    && pip3 install --no-cache-dir supervisor==4.2.5 \
    && microdnf clean all \
    && rm -rf /var/cache/yum /var/cache/dnf

# Copy verified official phpMyAdmin 5.2.2 application files from official image stage
RUN rm -rf /var/www/html/* \
    && mkdir -p /var/www/html/tmp /etc/phpmyadmin /run/php-fpm /run/httpd /var/log/supervisor /var/lib/php/session
COPY --from=phpmyadmin_source /var/www/html /var/www/html

# Copy phpMyAdmin, Apache, Supervisor configuration and scripts
COPY docker/database/config/config.inc.php /etc/phpmyadmin/config.inc.php
COPY docker/database/config/phpmyadmin.conf /etc/httpd/conf.d/phpmyadmin.conf
COPY docker/database/config/supervisord.conf /etc/supervisord.conf
COPY docker/database/entrypoint.sh /usr/local/bin/restaurant-db-entrypoint.sh
COPY docker/database/healthcheck.sh /usr/local/bin/restaurant-db-healthcheck.sh

# Normalize line endings, permissions, and Apache PHP-FPM runtime directories
RUN sed -i 's/\r$//' /usr/local/bin/restaurant-db-entrypoint.sh /usr/local/bin/restaurant-db-healthcheck.sh /etc/supervisord.conf /etc/httpd/conf.d/phpmyadmin.conf /etc/phpmyadmin/config.inc.php \
    && chmod +x /usr/local/bin/restaurant-db-entrypoint.sh /usr/local/bin/restaurant-db-healthcheck.sh \
    && chown -R apache:apache /var/www/html/tmp /var/lib/php/session \
    && chmod 770 /var/www/html/tmp /var/lib/php/session \
    && rm -f /etc/httpd/conf.d/welcome.conf /etc/httpd/conf.d/autoindex.conf /etc/httpd/conf.d/userdir.conf

EXPOSE 3306 80

HEALTHCHECK --interval=15s --timeout=5s --start-period=40s --retries=8 \
    CMD ["/usr/local/bin/restaurant-db-healthcheck.sh"]

ENTRYPOINT ["/usr/local/bin/restaurant-db-entrypoint.sh"]
