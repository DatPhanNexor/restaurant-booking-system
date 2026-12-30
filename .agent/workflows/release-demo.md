---
description: Pre-release verification and live demonstration checklist for Restaurant Booking System
---

# Release Demo Workflow

1. Run `.agent\scripts\validate-project.ps1` and verify all checks report PASS.
2. Confirm `http://localhost:8080` renders **Hệ thống đặt bàn nhà hàng** / **Restaurant Booking System** with `TP. Hồ Chí Minh, Việt Nam`, `0000 000 000`, `contact@example.com`, working **VI | EN** switching, and working **Light / Dark / System** theme switching.
3. Confirm demo accounts work (`customer@example.com` / `Customer@123`, `admin@example.com` / `Admin@123`) across reservations, menu ordering, payment selection/history, and admin management.
4. Confirm phpMyAdmin (`http://127.0.0.1:8081`) and RabbitMQ Management (`http://127.0.0.1:15672`) are accessible locally.
5. Run `npm run demo:headed` inside `e2e/` for a visible Chromium desktop walkthrough.
6. Keep `README.md`, `docs/assets/image-sources.md`, and Mermaid diagrams synchronized with the verified code.
