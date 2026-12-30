---
name: java-core-clean-code
description: Apply clean Java 21 OOP, records, enums, Optional, Java Time API, and clear exception hierarchies.
---

# Java Core Clean Code Skill

## Checklist
- Prefer immutable Java `record` types for read projections and domain events.
- Model finite states and roles with `enum` classes encapsulating Vietnamese labels and valid transition methods (e.g., `ReservationStatus.canTransitionTo`).
- Use constructor injection and `final` fields on all Spring beans.
- Use `Clock` (`Asia/Ho_Chi_Minh`) for deterministic date/time calculations.
- Keep methods small, single-purpose, and readable by Software Engineering students.
