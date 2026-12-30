---
name: spring-boot-development
description: Build and maintain Spring Boot 4.0.6 modular monolith modules (Web MVC, JPA, Security 7, Bean Validation) for Restaurant Booking System.
---

# Spring Boot Development Skill

## Workflow
1. Identify the target domain package under `com.restaurant.booking` (`auth`, `restaurant`, `diningtable`, `reservation`, `notification`, `messaging`, `admin`, `common`, `config`).
2. Keep entities normalized with explicit `@Table`/`@Column` names; never expose JPA entities directly as untrusted form-binding targets.
3. Implement validation via Jakarta Bean Validation on request DTOs and enforce domain invariants inside `@Service` methods.
4. Keep `spring.jpa.open-in-view=false` and use `JOIN FETCH` queries for views needing associated entities.
5. Verify with `$env:JAVA_HOME = 'D:\Program Files\Java\jdk-21.0.12'; .\mvnw.cmd -B clean verify`.
