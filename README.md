# Nearby Parkings

<<<<<<< HEAD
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
=======
API REST qui renvoie les parkings proches d'une position, avec le nombre de places libres en temps réel.

Pour l'instant, la seule source branchée est l'open data de Grand Poitiers. Le code est organisé pour qu'ajouter une autre ville, avec une autre URL et un autre format, ne touche ni au contrat REST ni à la logique de recherche.

Ce dépôt ne contient que la partie serveur.

## Contexte

Une application mobile affiche les parkings autour de l'utilisateur et leurs places libres. Chaque ville publie ses données à sa manière, mais l'application mobile ne doit parler qu'à une seule API, toujours la même.

## Choix techniques

**Java 25 et Spring Boot 3.5.** Spring Boot était demandé. Java 25 est une version LTS, ce qui permet de rester sur une base maintenue.

**Architecture hexagonale.** C'est le choix qui répond directement à l'exigence multi-villes. Le service de recherche ne connaît qu'une interface, `ParkingProvider`. Il ne sait pas d'où viennent les données ni dans quel format. Chaque ville fournit sa propre implémentation.

**Une seule instance pour toutes les villes.** La ville est un paramètre de la requête, et le service choisit le bon fournisseur. Le contraire, un déploiement par ville, ne passe pas à l'échelle d'une région.

**La proximité est calculée côté serveur.** La source de Poitiers renvoie tous les parkings de la ville sans filtre géographique. On les lit donc en un appel, on les met en cache, puis on calcule la distance, on filtre par rayon et on trie. Une autre ville dont la source filtre déjà pourra être branchée de la même façon : le service ne change pas.

**Distance à vol d'oiseau.** Formule de haversine. Je n'ai pas de données routières, et pour classer des parkings à l'échelle d'une ville, l'ordre obtenu est très proche de celui d'un trajet réel. C'est une limite assumée, notée plus bas.

**Cache Caffeine, 60 secondes.** La source change toutes les quelques minutes, inutile de l'appeler à chaque requête. Le cache passe par Spring Cache et se règle dans `application.yml`. Un échec de la source n'est pas mis en cache.

**MapStruct et Lombok.** Pour ne pas écrire à la main des conversions et des constructeurs répétitifs. MapStruct est configuré pour faire échouer la compilation si un champ de destination n'est pas rempli, ce qui évite les oublis silencieux.

**Classes immuables.** Les objets du modèle n'ont pas de setters. Un relevé de parking ne change pas après sa création, et un objet immuable peut être partagé sans risque, par exemple dans le cache.

**Un seul format d'erreur.** Toutes les erreurs renvoient le même corps JSON, décrit dans Swagger. Le client n'a qu'une structure à gérer.

**Spring Boot Actuator.** Pour la santé de l'application et les sondes liveness et readiness utiles à un orchestrateur.
>>>>>>> c83c3c59c7782c7b946cf4cd238eba5c207ce70e

## Architecture

```
<<<<<<< HEAD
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
=======
api              entrée HTTP : contrôleur, DTO, mapper, erreurs
service          cas d'usage : interface et implémentation de la recherche
domain           modèle, exceptions, port de sortie
infrastructure   un sous-package par ville
config           câblage : cache, OpenAPI, création du service
util             calcul de distance
```

Le chemin d'une requête :

```
ParkingController → NearbyParkingsService → ParkingProvider → source open data
```

Le contrôleur valide les paramètres puis appelle le service. Le service retrouve le fournisseur de la ville, récupère ses parkings, calcule les distances, filtre, trie et limite. Le fournisseur de Poitiers appelle la source, convertit les données vers le modèle commun, et passe par le cache.

Le service et le domaine n'ont aucune annotation Spring. C'est `UseCaseConfig` qui les crée. Ainsi la logique métier se teste sans démarrer de contexte.

### Ajouter une ville

1. Créer `infrastructure/provider/<ville>`.
2. Y écrire le DTO du format de la source, un mapper vers `Parking`, et une classe qui implémente `ParkingProvider`.
3. Déclarer l'URL dans `application.yml`, sous `parking.sources.<ville>`.

Le service trouve les fournisseurs par injection. Rien d'autre ne change, et le contrat REST non plus.
>>>>>>> c83c3c59c7782c7b946cf4cd238eba5c207ce70e

## Lancer le projet

Il faut le JDK 25 et Maven.

```bash
mvn spring-boot:run
```

<<<<<<< HEAD
L'application écoute sur le port 8080, avec le profil `dev`. Pour la production, ajouter `--spring.profiles.active=prod`. L'URL de la source se change avec la variable `POITIERS_URL`.

## API (Swagger)

Swagger UI : http://localhost:8080/swagger-ui/index.html

![Swagger UI](docs/swagger.png)
=======
Ou, avec le jar :

```bash
mvn clean package
java -jar target/nearby-parkings-0.0.1-SNAPSHOT.jar
```

L'application écoute sur le port 8080 avec le profil `dev`. Pour la production, ajouter `--spring.profiles.active=prod`.

Ce qui se règle dans `src/main/resources/application.yml`, avec une variable d'environnement quand c'est utile :

- `parking.sources.poitiers.url`, variable `POITIERS_URL`.
- `parking.sources.poitiers.max-results`, le nombre maximum de parkings lus en un appel.
- `spring.cache.caffeine.spec`, la taille et la durée du cache.
- `spring.http.client.connect-timeout` et `read-timeout`, les délais vers la source.
- `SWAGGER_ENABLED`, pour couper Swagger si besoin.

Le profil `dev` active les logs de debug, les détails de santé et les endpoints `caches` et `metrics`. Le profil `prod` n'expose que `health` et `info`.

## API (Swagger)

La documentation interactive est sur http://localhost:8080/swagger-ui/index.html et la spécification sur http://localhost:8080/v3/api-docs.
>>>>>>> c83c3c59c7782c7b946cf4cd238eba5c207ce70e

```
GET /api/v1/parkings?city=poitiers&latitude=46.5802&longitude=0.3404&radius=1000&limit=20
```

<<<<<<< HEAD
`city`, `latitude` et `longitude` sont obligatoires. `radius` vaut 1000 mètres par défaut, de 1 à 10000. `limit` vaut 20, de 1 à 100. Les parkings sont triés du plus proche au plus loin.

Exemple de réponse, code 200 :
=======
`city`, `latitude` et `longitude` sont obligatoires. `radius` vaut 1000 mètres par défaut, de 1 à 10000. `limit` vaut 20 par défaut, de 1 à 100.

Réponse, triée du plus proche au plus loin :
>>>>>>> c83c3c59c7782c7b946cf4cd238eba5c207ce70e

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

<<<<<<< HEAD
`freeSpaces` et `capacity` sont absents quand la source ne les fournit pas. Une liste vide `[]` veut dire qu'aucun parking n'est dans le rayon.

Exemple d'erreur, code 400 :
=======
`freeSpaces` et `capacity` sont absents quand la source ne les donne pas. Une absence n'est pas un parking complet. Une liste vide veut dire qu'aucun parking n'est dans le rayon.

Les erreurs ont toutes la même forme :
>>>>>>> c83c3c59c7782c7b946cf4cd238eba5c207ce70e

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

<<<<<<< HEAD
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
=======
On renvoie 400 pour un paramètre manquant ou invalide, 404 pour une ville non supportée, 405 pour une mauvaise méthode HTTP et 503 quand la source est indisponible.
>>>>>>> c83c3c59c7782c7b946cf4cd238eba5c207ce70e

## Tests

```bash
mvn clean verify
```

<<<<<<< HEAD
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
=======
Les tests suivent la structure du code :

- Le domaine et le service sont testés en unitaire, sans Spring : distance, validation des coordonnées, filtre, tri, limite, choix de la ville. Plusieurs cas sont paramétrés.
- L'adaptateur de Poitiers est testé contre une fausse source WireMock : lecture normale, erreur 500, corps illisible, source injoignable.
- Le contrôleur est testé avec `@WebMvcTest`, sans charger toute l'application : validation, codes d'erreur et format JSON.
- Un test d'intégration démarre l'application complète sur une fausse source. Il vérifie la recherche, le cache, les erreurs, OpenAPI et la santé.

## Problèmes identifiés non traités

- **Parkings sans coordonnées.** Certains parkings de la source n'ont pas de position. Ils sont ignorés de la recherche, donc invisibles pour l'utilisateur.
- **Données amont incohérentes.** La source publie parfois plus de places libres que la capacité, ou un nombre négatif. Je borne la valeur entre 0 et la capacité, sans signaler l'anomalie dans la réponse.
- **Fraîcheur.** `updatedAt` est exposé, mais aucun seuil de péremption n'est appliqué. Une donnée ancienne est servie comme une donnée récente.
- **Choix de la ville.** C'est le client qui l'indique. L'API ne la déduit pas de la position et ne liste pas les villes supportées.
- **Taille de la source.** La lecture est limitée par `max-results`. Au-delà, les parkings suivants sont ignorés, avec un avertissement dans les logs.
- **Cache.** Une durée unique pour toutes les villes, en mémoire, non partagée entre plusieurs instances.
- **Résilience.** Pas de relance ni de coupe-circuit. Une source lente retient la requête jusqu'au délai de 5 secondes.
- **Sécurité.** Pas d'authentification ni de limitation de débit.
- **Distance.** À vol d'oiseau, sans tenir compte des routes.
- **Une seule ville réelle.** L'extensibilité repose sur l'architecture et sur les tests du service avec plusieurs villes factices. Aucune seconde source réelle n'est branchée.

## Pistes d'amélioration

- Déduire la ville de la position avec des zones géographiques.
- Factoriser un fournisseur de base, appel HTTP, cache et erreurs, pour réduire le code d'une nouvelle ville.
- Un adaptateur piloté par configuration pour les sources JSON de même structure.
- Relance et coupe-circuit avec Resilience4j, et rafraîchissement du cache en arrière-plan.
- Redis pour partager le cache entre plusieurs instances.
- Alertes sur la fraîcheur des données.
- Docker et intégration continue.
>>>>>>> c83c3c59c7782c7b946cf4cd238eba5c207ce70e
