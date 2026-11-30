# Portail web d'entreprise — Gestion des employés

Application full-stack de gestion des employés, des congés et de la communication interne : un front-end **VueJS 3 + Bootstrap 5** qui consomme une API REST **Spring Boot 3** sécurisée par **JWT**, dont la couche d'accès aux données repose sur **Hibernate (JPA)** et **PostgreSQL**. Le back-end est couvert par des tests unitaires et d'intégration **JUnit 5 + Mockito**.

![Tableau de bord du portail RH](docs/screenshots/dashboard.jpg)

## Captures d'écran

| Calendrier des absences | Validation des congés |
|---|---|
| ![Calendrier des absences](docs/screenshots/calendrier.jpg) | ![Validation des congés](docs/screenshots/conges.jpg) |
| **Fiche employé** | **Annonces** |
| ![Fiche employé](docs/screenshots/fiche.jpg) | ![Annonces](docs/screenshots/annonces.jpg) |
| **Annuaire des employés** | **Connexion** |
| ![Annuaire des employés](docs/screenshots/employes.jpg) | ![Connexion](docs/screenshots/login.jpg) |

## Fonctionnalités

- **Authentification et rôles** (Spring Security, JWT HS256, mots de passe BCrypt) :
  - `ADMIN` (RH) : accès complet, voit les salaires, valide les congés, gère les comptes ;
  - `EMPLOYEE` : consulte l'annuaire (sans les salaires) et gère ses propres demandes de congé.
- **Gestion des congés** : demande → validation / refus (avec commentaire) → annulation possible tant que le congé n'a pas commencé.
  - calcul automatique des jours ouvrés, hors week-ends et **jours fériés français** (y compris Pâques, Ascension, Pentecôte) ;
  - détection des chevauchements avec les demandes en cours ou validées ;
  - **solde annuel de congés payés** (25 jours, configurable) : pris, en attente, restants.
- **Calendrier des absences** : planning mensuel de l'équipe (filtrable par département) avec week-ends et jours fériés. Les employés ne voient que les absences validées, sans le motif des autres (un arrêt maladie reste privé). Les RH voient aussi les demandes en attente.
- **Annonces** : fil d'actualités de l'entreprise publié par les RH, avec des catégories (information, événement, RH, informatique) et des annonces épinglées. Les dernières annonces apparaissent sur le tableau de bord.
- **Notifications** : une cloche dans la barre de navigation, mise à jour automatiquement. Les RH sont prévenus des nouvelles demandes et des annulations ; l'employé est prévenu quand sa demande est validée, refusée ou annulée.
- **Journal d'audit** (RH) : historique des créations, modifications, suppressions, validations, connexions et **tentatives de connexion échouées**, filtrable par utilisateur, objet et action.
- **Documentation de l'API** : Swagger UI sur `/swagger-ui.html` (bouton *Authorize* pour coller le jeton JWT).
- **Tableau de bord** : effectif, absents du jour, demandes à traiter, salaire moyen (admin), dernières annonces, effectif par département, répartition par statut, solde personnel.
- **Employés** : liste paginée et triable, recherche plein texte, filtres par département et par statut, création / modification / suppression, **export CSV** (compatible Excel, protégé contre l'injection de formules).
- **Fiche employé** : informations, ancienneté, solde et historique des congés, création du compte d'accès au portail.
- **Départements** : création, renommage, suppression (refusée tant que des employés y sont rattachés).
- **Compte utilisateur** : changement de mot de passe, expiration de session gérée côté client.
- Erreurs renvoyées au format `ProblemDetail` (RFC 7807) et affichées champ par champ dans les formulaires.

### Comptes de démonstration

| Identifiant | Mot de passe | Rôle |
|---|---|---|
| `admin` | `admin123` | Administrateur RH |
| `sarah.benali` | `employe123` | Employée |
| `thomas.martin` | `employe123` | Employé |

## Stack technique

| Couche | Technologies |
|---|---|
| Front-end | VueJS 3 (Composition API), Vue Router, Bootstrap 5, Bootstrap Icons, Vite |
| Back-end | Java 21, Spring Boot 3.5 (Web, Data JPA, Validation, Security, OAuth2 Resource Server), springdoc-openapi, Maven |
| Persistance | Hibernate / JPA, PostgreSQL 16 |
| Tests | JUnit 5, Mockito, AssertJ, MockMvc, H2 (mode PostgreSQL) |

## Architecture

```
frontend/  (Vue 3 + Bootstrap)          backend/  (Spring Boot)
  views/  ──fetch /api──▶  security/   filtre JWT + règles d'accès par rôle
  components/  (Bearer)    web/        contrôleurs REST + gestion des erreurs
  api/client.js            service/    règles métier (congés, soldes, jours ouvrés, unicité…)
  auth.js                  repository/ Spring Data JPA + requêtes JPQL (recherche, agrégats)
                           model/      entités Hibernate :
                                         Employee ──N:1──▶ Department
                                         LeaveRequest ──N:1──▶ Employee
                                         AppUser ──1:1──▶ Employee
                                         Notification ──N:1──▶ AppUser
                                         Announcement, AuditEntry
                                 │
                                 ▼
                            PostgreSQL
```

## API REST

Toutes les routes (sauf la connexion) exigent l'en-tête `Authorization: Bearer <token>`.

| Méthode | URL | Accès | Description |
|---|---|---|---|
| POST | `/api/auth/login` | public | Connexion, renvoie le JWT |
| GET | `/api/auth/me` | connecté | Utilisateur courant |
| PUT | `/api/auth/password` | connecté | Changement de mot de passe |
| GET | `/api/leaves?status=&employeeId=` | connecté | Demandes (les employés ne voient que les leurs) |
| GET | `/api/leaves/balance?employeeId=&year=` | connecté | Solde de congés payés |
| POST | `/api/leaves` | connecté | Nouvelle demande |
| POST | `/api/leaves/{id}/approve` · `/reject` | admin | Validation / refus |
| POST | `/api/leaves/{id}/cancel` | demandeur ou admin | Annulation |
| GET | `/api/leaves/calendar?from=&to=&departmentId=` | connecté | Calendrier des absences (62 jours max) |
| GET | `/api/leaves/holidays?year=` | connecté | Jours fériés de l'année |
| GET | `/api/announcements?category=` | connecté | Fil d'annonces |
| POST / PUT / DELETE | `/api/announcements[/{id}]` | admin | Gestion des annonces |
| GET | `/api/notifications` | connecté | Mes notifications + nombre de non lues |
| POST | `/api/notifications/{id}/read` · `/read-all` | connecté | Marquer comme lue(s) |
| GET | `/api/audit?actor=&entityType=&action=` | admin | Journal d'audit |
| GET | `/api/employees/export` | admin | Export CSV |
| GET / POST | `/api/employees/{id}/account` | admin | Compte d'accès de l'employé |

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

Variables d'environnement du back-end : `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` (32 caractères minimum, **à définir en production**), `API_DOCS_ENABLED` (`false` pour désactiver Swagger en production), `CORS_ORIGINS`, `SEED_DATA` (`false` pour ne pas insérer les données de démonstration).

## Tests

```bash
cd backend
mvn test
```

84 tests, sans base de données externe (H2 en mode PostgreSQL) :

- **Tests unitaires (Mockito)** — `EmployeeServiceTest`, `DepartmentServiceTest`, `LeaveServiceTest`, `NotificationServiceTest` : règles métier isolées (chevauchements, solde insuffisant, droits du demandeur, workflow de validation, confidentialité du calendrier, destinataires des notifications, traces d'audit, export CSV), avec une horloge figée pour des dates reproductibles.
- **Calcul des jours ouvrés** — `WorkingDaysTest` : date de Pâques, jours fériés fixes et mobiles.
- **Tests de la couche web** — `EmployeeControllerTest` (`@WebMvcTest` + Spring Security) : codes HTTP, validation, 401 / 403 selon le rôle, masquage du salaire.
- **Tests de la couche de données** — `EmployeeRepositoryTest` (`@DataJpaTest`) : requêtes JPQL de recherche, pagination, agrégats, contrainte d'unicité.
- **Tests d'intégration** — `EmployeeApiIntegrationTest`, `SecurityAndLeaveIntegrationTest`, `PortalFeaturesIntegrationTest` (`@SpringBootTest`) : scénarios complets avec de vrais JWT — connexion, contrôle d'accès, workflow de congé, création de compte, changement de mot de passe, annonces, notifications échangées entre employé et RH, journal d'audit (y compris les connexions échouées), calendrier et documentation OpenAPI.
