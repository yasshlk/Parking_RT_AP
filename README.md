# Nearby Parkings

API REST qui renvoie les parkings proches d'une position, avec leurs places libres en temps réel. La source actuelle est l'open data de Grand Poitiers. Une autre ville, avec une autre URL et un autre format, s'ajoute sans changer l'API exposée.

## Contexte

Une application mobile affiche les parkings autour de l'utilisateur. Chaque ville publie ses données à sa manière, mais l'application ne parle qu'à une seule API. Ce dépôt ne contient que la partie serveur.

## Choix techniques

- **Java 25, Spring Boot 3.5.** Spring Boot était demandé, Java 25 est une version LTS.
- **Architecture hexagonale.** Le service ne connaît que l'interface `ParkingProvider`. Chaque ville fournit sa propre implémentation, donc le format de la source n'atteint jamais la logique de recherche.
- **Une seule instance pour toutes les villes.** La ville est un paramètre de la requête, pas un déploiement par ville.
- **Proximité calculée côté serveur.** La source de Poitiers renvoie tous ses parkings sans filtre géographique. On les lit en un appel, puis on calcule la distance à vol d'oiseau, on filtre par rayon et on trie.
- **Cache Caffeine de 60 secondes** via Spring Cache, pour ne pas appeler la source à chaque requête.
- **MapStruct et Lombok** pour éviter le code répétitif, avec des classes immuables.
- **Un seul format d'erreur**, décrit dans Swagger.

## Architecture

```
api              contrôleur REST, DTO, mapper, erreurs
service          cas d'usage : la recherche
domain           modèle, exceptions, port de sortie
infrastructure   un sous-package par ville
config           câblage Spring
util             calcul de distance
```

`ParkingController` appelle `NearbyParkingsService`, qui récupère les parkings auprès du `ParkingProvider` de la ville, puis calcule, filtre et trie. Le domaine et le service n'ont aucune annotation Spring : `UseCaseConfig` les crée.

Pour ajouter une ville, il suffit d'écrire son `ParkingProvider` dans `infrastructure/provider/<ville>`, avec le DTO et le mapper de sa source, et de déclarer son URL dans `application.yml`.

## Dépendances

| Dépendance | Version | Rôle |
|---|---|---|
| `spring-boot-starter-web` | 3.5.16 | API REST |
| `spring-boot-starter-validation` | 3.5.16 | Validation des paramètres |
| `spring-boot-starter-actuator` | 3.5.16 | Santé et métriques |
| `spring-boot-starter-cache` | 3.5.16 | Abstraction de cache |
| `caffeine` | gérée par Spring Boot | Cache en mémoire |
| `springdoc-openapi-starter-webmvc-ui` | 2.8.17 | Swagger UI et OpenAPI |
| `mapstruct` | 1.6.3 | Génération des mappers |
| `lombok` | gérée par Spring Boot | Getters, builders, logs |
| `spring-boot-starter-test` | 3.5.16 | JUnit 5, AssertJ, Mockito, MockMvc |
| `wiremock-standalone` | 3.13.2 | Fausse source pour les tests |

## Lancer le projet

Il faut le JDK 25 et Maven.

```bash
mvn spring-boot:run
```

L'application écoute sur le port 8080, avec le profil `dev`. Pour la production, ajouter `--spring.profiles.active=prod`. L'URL de la source se change avec la variable `POITIERS_URL`.

## API (Swagger)

Swagger UI : http://localhost:8080/swagger-ui/index.html

![Swagger UI](docs/swagger.png)

```
GET /api/v1/parkings?city=poitiers&latitude=46.5802&longitude=0.3404&radius=1000&limit=20
```

`city`, `latitude` et `longitude` sont obligatoires. `radius` vaut 1000 mètres par défaut, de 1 à 10000. `limit` vaut 20, de 1 à 100. Les parkings sont triés du plus proche au plus loin.

Exemple de réponse, code 200 :

```json
[
  {
    "id": "2",
    "name": "HOTEL DE VILLE",
    "city": "poitiers",
    "latitude": 46.5793,
    "longitude": 0.3385,
    "freeSpaces": 201,
    "capacity": 625,
    "distanceMeters": 171.7,
    "updatedAt": "2026-12-01T10:54:39Z"
  }
]
```

`freeSpaces` et `capacity` sont absents quand la source ne les fournit pas. Une liste vide `[]` veut dire qu'aucun parking n'est dans le rayon.

Exemple d'erreur, code 400 :

```json
{
  "timestamp": "2026-12-01T10:54:39Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Invalid request parameters",
  "path": "/api/v1/parkings",
  "violations": ["latitude: doit être inférieur ou égal à 90"]
}
```

Toutes les erreurs ont ce corps, sans le champ `violations` quand il ne s'agit pas d'un paramètre invalide : 400 pour un paramètre manquant ou invalide, 404 pour une ville inconnue, 405 pour une méthode non supportée, 503 quand la source est indisponible.

### Endpoints

| Méthode | Chemin | Rôle |
|---|---|---|
| GET | `/api/v1/parkings` | Recherche des parkings proches |
| GET | `/swagger-ui/index.html` | Documentation interactive |
| GET | `/v3/api-docs` | Spécification OpenAPI |
| GET | `/actuator/health` | État de l'application |
| GET | `/actuator/health/liveness` et `/actuator/health/readiness` | Sondes d'un orchestrateur |
| GET | `/actuator/info` | Nom, description et version |
| GET | `/actuator/caches` et `/actuator/metrics` | Caches et métriques, profil `dev` seulement |

## Tests

```bash
mvn clean verify
```

Tests unitaires du domaine et du service, test de l'adaptateur Poitiers contre une fausse source WireMock, `@WebMvcTest` pour le contrôleur, et un test d'intégration de l'application complète.

## Problèmes identifiés non traités

- Les parkings sans coordonnées dans la source sont ignorés de la recherche.
- Les places libres incohérentes sont bornées entre 0 et la capacité, sans signalement.
- Aucun seuil de péremption sur `updatedAt`.
- La ville est choisie par le client, l'API ne la déduit pas de la position.
- Le cache est en mémoire, avec une durée unique pour toutes les villes.
- Pas de relance ni de coupe-circuit si la source est lente.
- Pas d'authentification.
- Seul Poitiers est branché : l'ajout d'une ville est prévu par l'architecture mais n'est pas démontré avec une seconde source.

## Pistes d'amélioration

- Déduire la ville depuis la position, avec des zones géographiques.
- Ajouter relance et coupe-circuit avec Resilience4j.
