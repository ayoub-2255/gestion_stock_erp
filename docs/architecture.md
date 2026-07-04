# Architecture AMP Stock

Le projet utilise un monolithe modulaire Spring Boot. Chaque domaine est isole par package afin de pouvoir extraire progressivement des microservices sans compliquer l'exploitation.

## Modules

- Auth et utilisateurs: connexion JWT, roles et sessions futures.
- Catalog: categories, sous-categories, produits, marques, unites.
- Inventory: entrepots, mouvements, alertes sous seuil.
- Partners: clients et fournisseurs avec CRUD.
- Purchases/Sales: commandes simples avec creation et mise a jour.
- Finance: paiements, caisse, banque, tresorerie.
- Dashboard: indicateurs, agregats mensuels, activite recente.
- AI: assistant metier avec fallback local et integration Groq optionnelle.
- Reports: exports CSV MVP, extension PDF/Excel prevue.

## Flux

Angular appelle `/api/v1/**` via un proxy local en developpement. Le backend consolide les donnees metier avec `JdbcTemplate`, initialise PostgreSQL via `schema.sql`, et expose Swagger. Le frontend utilise Tailwind CSS v4 pour un cockpit ERP dense et responsive.
