# Portail web d'entreprise — Gestion des employés

Application full-stack de gestion des employés : un front-end **VueJS 3 + Bootstrap 5** qui consomme une API REST **Spring Boot 3** dont la couche d'accès aux données repose sur **Hibernate (JPA)** et **PostgreSQL**. Le back-end est couvert par des tests unitaires et d'intégration **JUnit 5 + Mockito**.

## Fonctionnalités

- **Tableau de bord** : effectif total, employés actifs, nombre de départements, salaire moyen, effectif par département et répartition par statut.
- **Employés** : liste paginée et triable, recherche plein texte (nom, email, poste), filtres par département et par statut, création / modification dans une fenêtre modale avec validation, suppression avec confirmation.
- **Départements** : création, renommage, suppression (refusée tant que des employés y sont rattachés), lien direct vers les employés du département.
- Erreurs de validation renvoyées par l'API au format `ProblemDetail` (RFC 7807) et affichées champ par champ dans les formulaires.

## Stack technique

| Couche | Technologies |
|---|---|
| Front-end | VueJS 3 (Composition API), Vue Router, Bootstrap 5, Bootstrap Icons, Vite |
| Back-end | Java 21, Spring Boot 3.5 (Web, Data JPA, Validation), Maven |
| Persistance | Hibernate / JPA, PostgreSQL 16 |
| Tests | JUnit 5, Mockito, AssertJ, MockMvc, H2 (mode PostgreSQL) |

## Architecture

```
frontend/  (Vue 3 + Bootstrap)          backend/  (Spring Boot)
  views/  ──fetch /api──▶  web/        contrôleurs REST + gestion des erreurs
  components/              service/    règles métier (unicité email, suppression département…)
  api/client.js            repository/ Spring Data JPA + requêtes JPQL (recherche, agrégats)
                           model/      entités Hibernate : Employee ──N:1──▶ Department
                                 │
                                 ▼
                            PostgreSQL
```

## API REST

| Méthode | URL | Description |
|---|---|---|
| GET | `/api/employees?q=&departmentId=&status=&page=&size=&sort=` | Recherche paginée |
| GET | `/api/employees/{id}` | Détail d'un employé |
| POST | `/api/employees` | Création (201 + `Location`) |
| PUT | `/api/employees/{id}` | Modification |
| DELETE | `/api/employees/{id}` | Suppression (204) |
| GET | `/api/employees/stats` | Statistiques du tableau de bord |
| GET / POST | `/api/departments` | Liste (avec nombre d'employés) / création |
| GET / PUT / DELETE | `/api/departments/{id}` | Détail / modification / suppression (409 si non vide) |

## Lancer le projet

Prérequis : Java 21, Maven, Node.js 18+, Docker (ou un PostgreSQL local).

```bash
# 1. Base de données PostgreSQL
docker compose up -d

# 2. API Spring Boot (http://localhost:8080) — insère des données de démonstration au premier démarrage
cd backend
mvn spring-boot:run

# 3. Front-end Vue (http://localhost:5173) — les appels /api sont redirigés vers le back-end
cd frontend
npm install
npm run dev
```

Variables d'environnement du back-end : `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `CORS_ORIGINS`, `SEED_DATA` (`false` pour ne pas insérer les données de démonstration).

## Tests

```bash
cd backend
mvn test
```

33 tests, sans base de données externe (H2 en mode PostgreSQL) :

- **Tests unitaires (Mockito)** — `EmployeeServiceTest`, `DepartmentServiceTest` : règles métier isolées avec des repositories simulés.
- **Tests de la couche web** — `EmployeeControllerTest` (`@WebMvcTest`) : codes HTTP, validation, format des erreurs.
- **Tests de la couche de données** — `EmployeeRepositoryTest` (`@DataJpaTest`) : requêtes JPQL de recherche, pagination, agrégats, contrainte d'unicité.
- **Tests d'intégration** — `EmployeeApiIntegrationTest` (`@SpringBootTest`) : scénarios complets HTTP → service → Hibernate → base.
