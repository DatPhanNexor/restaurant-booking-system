<?php
declare(strict_types=1);

/**
 * Local demonstration phpMyAdmin 5.2.2 configuration for restaurant-database.
 * - Connects strictly to internal MySQL (127.0.0.1:3306) within the same demo container.
 * - Cookie authentication only (never auto-login as root, no hardcoded database passwords).
 * - Arbitrary external server connections strictly disabled.
 */

$secretFile = '/etc/phpmyadmin/blowfish.secret';
$secret = is_readable($secretFile) ? trim((string) file_get_contents($secretFile)) : '';
$cfg['blowfish_secret'] = strlen($secret) >= 32 ? $secret : hash('sha256', (string) gethostname());

$cfg['AllowArbitraryServer'] = false;
$cfg['VersionCheck'] = false;
$cfg['TempDir'] = '/var/www/html/tmp';
$cfg['UploadDir'] = '';
$cfg['SaveDir'] = '';

$i = 1;
$cfg['Servers'][$i]['verbose'] = 'MySQL 8.0 (restaurant-database)';
$cfg['Servers'][$i]['auth_type'] = 'cookie';
$cfg['Servers'][$i]['host'] = '127.0.0.1';
$cfg['Servers'][$i]['port'] = '3306';
$cfg['Servers'][$i]['connect_type'] = 'tcp';
$cfg['Servers'][$i]['compress'] = false;
$cfg['Servers'][$i]['AllowNoPassword'] = false;
