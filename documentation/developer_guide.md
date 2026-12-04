# Udvikler-vejledning

## 0. Forudsætninger

Kontrollér følgende, før du går i gang:

| Behov            | Krav                                                                         |
|------------------|------------------------------------------------------------------------------|
| **JDK**          | Version 25                                                                   |
| **Maven**        | 3.9 eller nyere                                                              |
| **Docker**       | Docker med Docker Compose, og Docker skal være startet                       |
| **Ledige porte** | `80`, `3306`, `3307`, `8080`, `8081`, `8040` og `5005` (kun til fejlsøgning) |

`mvn -v` viser, hvilken JDK Maven bruger. Hvis det ikke er JDK 25, så peg `JAVA_HOME` på en JDK 25 for den aktuelle
kørsel.

Både integrationstests (Afsnit 1) og komponenten (Afsnit 2) bruger port 8080, 3306 og 3307.

---

## 1. Byg og test

Eksekvering af test med fungerende debugging:\
`mvn clean install`

Eksekvering af selvsamme test-sæt imod docker-compose:\
`mvn clean install -Pdocker-test`

Debugging vil i dette tilfælde ikke virke fordi tjenesten kører i en container som bygges on-demand af test-kørslen.

---

## 2. Kørsel af komponenten

Følg nedenstående trin for at starte *Klausuleret Tilskud – Valideringskomponent* og dertilhørende afhængigheder

---

### Trin 1 – Klargør miljøet

1. Sørg for, at **Docker** og **Docker Compose** er installeret og fungerer.
    - [Docker Installationsvejledning](https://docs.docker.com/get-docker/)
    - [Docker Compose Installationsvejledning](https://docs.docker.com/compose/install/)

2. Kontrollér, at du har adgang til nødvendige Docker-images:
    - [trifork/tilskud-sdm-db:latest](https://hub.docker.com/r/trifork/tilskud-sdm-db)
    - [kvalitetsit/klausuleret-tilskud-valideringskomponent:latest](https://hub.docker.com/r/kvalitetsit/klausuleret-tilskud-valideringskomponent)
    - [kvalitetsit/klausuleret-tilskud-valideringskomponent-documentation:latest](https://hub.docker.com/r/kvalitetsit/klausuleret-tilskud-valideringskomponent-documentation)
    - [kvalitetsit/klausuleret-tilskud-auth-gateway:latest](https://hub.docker.com/r/kvalitetsit/klausuleret-tilskud-auth-gateway)

---

### Trin 2 – Start applikationen

1. Naviger til [docker-compose.yaml](../compose/development/docker-compose.yaml).
2. Kør følgende kommando: `docker-compose up -d`

---

### Trin 3 – Verificér komponenten

Tjek komponentens health endpoint på http://localhost:8080/actuator/health

Tilgå Swagger UI for komponenten på http://localhost/openapi

Her kan du teste komponentens REST API'er. Både klausul håndtering og validering.

---

### 3. Opdatering af afhængigheder

Som standard bruger vi GitHub Actions som vores CI/CD-platform, og den kan også håndtere opdateringer af afhængigheder.
Vi benytter
GitHubs [Dependabot](https://docs.github.com/en/code-security/dependabot/dependabot-version-updates/configuring-dependabot-version-updates)
til at oprette pull requests med opdateringer af afhængigheder.

---
