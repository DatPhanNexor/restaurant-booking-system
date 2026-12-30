---
description: Strict workspace boundary and Git safety rules
---

# Workspace Safety Rules

- Restrict all file edits and commands strictly to `D:\Project\Ứng dụng\restaurant-booking-system`.
- Never modify sibling folders, unrelated repositories, global IDE settings, or `.git` history.
- Never execute destructive Git operations (`reset --hard`, `push --force`, `clean -fd`) or wipe Docker volumes (`docker compose down -v`) without explicit user authorization.
- Inspect every target file before editing or deleting; keep changes incremental, reversible, and verified.
