#!/usr/bin/env bash
set -euo pipefail

# 1. Verify MySQL 8.0 accepts local connections
mysqladmin ping -h 127.0.0.1 -P 3306 -uroot -p"${MYSQL_ROOT_PASSWORD}" --silent

# 2. Verify phpMyAdmin HTTP endpoint serves the login page on port 80
curl -fsS --max-time 4 http://127.0.0.1:80/ | grep -qi "phpMyAdmin"
