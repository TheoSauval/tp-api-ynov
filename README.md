# Catalogue API

API REST de gestion d'un catalogue de produits (Spring Boot 3.5, Java 17, H2 en memoire).

## Lancer

```bash
CATALOGUE_ADMIN_PASSWORD=monMotDePasse mvn spring-boot:run
```

L'application refuse de demarrer si `CATALOGUE_ADMIN_PASSWORD` n'est pas defini
(`CATALOGUE_ADMIN_USER` est optionnel, `admin` par defaut).

- API : http://localhost:8088/api/produits
- Documentation interactive (Swagger) : http://localhost:8088/swagger-ui.html

## Endpoints

| Methode | Route | Acces | Description |
|---|---|---|---|
| GET | `/api/produits?categorie=&q=&page=&size=&sort=` | public | Liste paginee et filtree |
| GET | `/api/produits/{id}` | public | Detail d'un produit |
| GET | `/api/admin/produits/{id}` | admin | Vue complete (prix d'achat, version) + `ETag` |
| POST | `/api/produits` | admin | Creation (201 + `Location`) |
| PUT | `/api/produits/{id}` | admin | Remplacement (en-tete `If-Match` conseille) |
| DELETE | `/api/produits/{id}` | admin | Suppression (204) |
| POST | `/api/produits/{id}/sorties-stock` | admin | Decrement de stock `{"quantite": 2}` |
| GET | `/api/produits/statistiques` | admin | Nombre de produits et valeur du stock |

Tri autorise sur : `id`, `nom`, `reference`, `prixUnitaire`, `stock`, `categorie`, `dateCreation`.

### Modifications concurrentes

Lire le produit via `GET /api/admin/produits/{id}`, puis renvoyer son `ETag` dans `If-Match` lors du `PUT` :

```bash
curl -u admin:pwd -X PUT -H 'Content-Type: application/json' -H 'If-Match: "3"' -d '{...}' localhost:8088/api/produits/1
```

Si quelqu'un a modifie le produit entre-temps, la reponse est `412 Precondition Failed` au lieu d'ecraser ses changements.

Authentification admin : HTTP Basic (`curl -u admin:monMotDePasse ...`).

Toutes les erreurs suivent la RFC 9457 (`application/problem+json`) : 400 donnees invalides
(avec la liste `erreurs` des champs en cause), 401 non authentifie, 403 interdit, 404 introuvable,
409 reference deja utilisee / stock insuffisant, 412 version perimee.

## Tests

```bash
mvn test
```
