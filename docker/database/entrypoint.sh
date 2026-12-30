#!/usr/bin/env bash
set -euo pipefail

# Ensure runtime directories exist with proper ownership after container restarts
mkdir -p /run/php-fpm /run/httpd /var/www/html/tmp /var/lib/php/session /var/log/supervisor
chown -R apache:apache /var/www/html/tmp /var/lib/php/session
chmod 770 /var/www/html/tmp /var/lib/php/session

# Generate a random 32-character phpMyAdmin blowfish secret at startup if none supplied via env
SECRET_FILE="/etc/phpmyadmin/blowfish.secret"
if [ -n "${PMA_BLOWFISH_SECRET:-}" ]; then
    printf '%s' "${PMA_BLOWFISH_SECRET}" > "${SECRET_FILE}"
elif [ ! -s "${SECRET_FILE}" ]; then
    openssl rand -hex 16 > "${SECRET_FILE}"
fi
chown root:apache "${SECRET_FILE}"
chmod 640 "${SECRET_FILE}"

# Remove stale Apache PID file if the container restarted uncleanly
rm -f /run/httpd/httpd.pid

# Exec supervisord as PID 1 so SIGTERM propagates cleanly to MySQL, PHP-FPM, and Apache HTTPD
exec /usr/local/bin/supervisord -c /etc/supervisord.conf
