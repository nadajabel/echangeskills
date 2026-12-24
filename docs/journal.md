# Journal de réalisation
## Prérequis
Le projet initial compile sur Java 21. Les tests d'origine ont validé l'accès JDBC, la reprise des données, les échanges et le transfert, mais autorisaient la confirmation anticipée. Les comptes de démonstration étaient les seuls points d'entrée. Le serveur renvoyait une chaîne fixe. Le générateur local ne conservait que le dernier parcours dans le menu. Aucun diagramme PlantUML existant dans le dossier.

## Jour 8
L'inscription crée un étudiant. Les créneaux se saisissent à la minute. Seul le demandeur réserve, par multiples de 30 minutes, au maximum 24 h par séance. Les deux participants peuvent annuler avant le premier début. Une annulation conserve toutes les lignes, ferme l'échange et restitue les SP bloqués. Pour réserver à nouveau, créer une nouvelle demande. Les tests déplacent uniquement les dates de leur base jetable.
Tests J8 réussis sur Java 21, y compris la suite JDBC isolée.

## Jour 9
Le client HTTP OpenAI ne reçoit que des données pédagogiques. Le menu demande une confirmation avant chaque requête. Gson valide le JSON. La génération locale est conservée et identifiée par son origine.
Les tests des trois niveaux et du serveur simulé passent, sans coût API.

## Jour 10
Le catalogue reste sous contrôle humain. La table etape_competences associe des libellés aux étapes. La vue progression_parcours calcule le taux à partir des statuts. La réputation départage les scores égaux. Les profils sans créneau futur sont exclus des recommandations. L'adaptation produit une nouvelle version.
Tests J10 validés en base jetable, incluant les droits et la progression à 100 %.

## Jour 11
Deux clients peuvent dialoguer sur la boucle locale. Le serveur reçoit un ticket consommable une fois pendant 30 secondes. Chaque envoi est persisté avant notification. Une connexion par étudiant reste active. Sans serveur, on conserve la boîte de réception JDBC.

Depuis SkillSwap, compiler une seule fois avec `powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\run.ps1 Build`. Garder MySQL actif et ouvrir trois terminaux VS Code.

1. `java -cp "out;lib/*" network.Server`
2. `java -cp "out;lib/*" network.Client` puis Sara
3. `java -cp "out;lib/*" network.Client` puis Omar

Utiliser les choix 9 et 10. Le client est aussi accessible via Main --mysql. Le serveur ne reçoit jamais le mot de passe. Configurer le même SKILLSWAP_PORT pour les trois terminaux.

Tests J11 réussis avec deux clients, un ticket rejoué refusé et un redémarrage.

## Jour 12
Le premier administrateur est créé hors menu avec dao.InitialiserAdmin, uniquement depuis un terminal local disposant des accès MySQL. Les contrôles de rôle sont répétés dans AdminService. Les évaluations anciennes ont une date inconnue, les nouvelles une date serveur. La désactivation conserve les historiques.
J12 validé après correction du DEFAULT de la date d'évaluation sous MySQL 8.4. Les contrôles de rôle, les notes et le menu ont été testés en base temporaire.

## Jour 13
Deux connexions concurrentes tentent de bloquer le même solde, puis un échec SQL est provoqué pendant le remboursement. Les tests contrôlent la restauration de l'état avant un nouvel essai. Les variables de test sont isolées et le service de messagerie de développement n'est pas sollicité.
La suite J13 passe, dont la concurrence, le rollback et le remboursement unique. Le contrôle statique local n'a détecté aucune clé dans le dossier du projet. Aucun dépôt Git local n'était présent pour contrôler un historique.

## Jour 14
Menu en deux colonnes, liste des demandes sans modification, guide de démonstration, diagrammes et revue du code. La commande Demo est facultative et crée une réservation passée avec blocage des points uniquement sur demande.

La vérification finale sur Java 21 inclut deux consoles réelles, la migration sur MySQL et les trois rendus PlantUML. Tous les scénarios automatisés passent. L'API payante et la saisie des secrets du premier administrateur sur le poste restent à l'initiative du propriétaire. Voir [les résultats détaillés](rapport_tests.md).
