# Base MySQL de SkillSwap

## Installation sous Windows

Le projet fournit MySQL Server 8.4 dans Docker. Installer Docker Desktop pour Windows si nécessaire, démarrer Docker Desktop en mode conteneurs Linux, puis ouvrir PowerShell dans le dossier `SkillSwap` contenant `compose.yaml`.

```powershell
docker version
docker compose version
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\database\mysql.ps1 Setup
docker compose ps
```

Le service `mysql` doit afficher `healthy`. La base `skillswap` écoute sur `127.0.0.1:3306`. Le volume `skillswap_donnees_mysql` conserve les données. Pour arrêter puis relancer le service, utiliser `docker compose stop mysql` puis `docker compose start mysql`. Éviter `down -v` car cette option supprime le volume.

À la première installation, le script génère deux secrets aléatoires dans `%LOCALAPPDATA%\SkillSwap\mysql`. Le compte applicatif `skillswap_local` utilise `local.txt`. Le compte d'administration utilise `root.txt`. Conserver ces fichiers privés. Si le volume existe et qu'un fichier manque, restaurer la sauvegarde du secret correspondant. Changer le contenu du fichier seul ne change pas le mot de passe dans MySQL.

### Autre possibilité avec un serveur Windows existant

Vérifier le serveur avec `Get-Service -Name 'MySQL*'` puis `mysql --version` si le client est dans le PATH. Si nécessaire, installer MySQL Community Server 8.4 pour Windows et configurer le service avec MySQL Configurator. Utiliser un seul serveur sur le port 3306. Pour une installation native, lancer les scripts dans Workbench avec un compte autorisé à créer la base, les tables et le déclencheur. Si le journal binaire limite la création des déclencheurs, demander à l'administrateur de créer le déclencheur. Configurer JDBC avec un compte applicatif dédié. Les commandes `Setup` et `Check` ciblent uniquement le conteneur Docker.

## MySQL Workbench

1. Installer MySQL Workbench si besoin. Ouvrir le menu Démarrer de Windows et rechercher **MySQL Workbench**.
2. Cliquer sur **+** à côté de **MySQL Connections**. Nommer la connexion **SkillSwap local** et choisir **Standard (TCP/IP)**.
3. Saisir l'hôte `127.0.0.1`, le port `3306` et l'utilisateur `skillswap_local`. Avec Docker, ouvrir le fichier local via `notepad "$env:LOCALAPPDATA\SkillSwap\mysql\local.txt"` sur un écran privé. Utiliser son contenu dans la boîte de dialogue du mot de passe, puis fermer le fichier. Le mot de passe des comptes étudiants sert uniquement dans la console Java.
4. Cliquer sur **Test Connection**, puis **OK** et ouvrir la connexion. Une éventuelle alerte de compatibilité de Workbench avec MySQL 8.4 concerne certaines fonctions graphiques. Les requêtes SQL permettent de vérifier la base directement.
5. Après `Setup`, passer directement à `queries_test.sql`. Pour une installation manuelle, ouvrir chaque fichier par **File > Open SQL Script** et exécuter le script complet avec l'éclair, sans sélection de texte, dans l'ordre suivant.

| Ordre | Script | Effet |
| --- | --- | --- |
| 1 | `database/schema.sql` | Crée la base, les tables InnoDB en utf8mb4, les contraintes et le déclencheur de portefeuille. |
| 2 | `migration_08.sql`, `migration_10.sql`, `migration_11.sql`, `migration_12.sql` | Exécuter ces quatre fichiers dans cet ordre, y compris sur une base neuve. |
| 3 | `database/seed.sql` | Ajoute les comptes, les compétences, les associations et les disponibilités manquantes. |
| 4 | `database/queries_test.sql` | Affiche les données et le matching en lecture seule, sans empreinte de mot de passe. |

Rafraîchir **Schemas**, puis développer **skillswap > Tables**. Sur une base neuve, vérifier les 15 tables et la vue `progression_parcours`, Sara et Omar, 3 compétences, 4 associations, 2 soldes de 40 SP et 0 SP bloqué. Le résultat du matching pour Python indique **Omar, DIRECT, 100**. Les échanges et parcours sont initialement vides.

Pour obtenir les mêmes résultats depuis PowerShell sans réimporter les données, exécuter la commande suivante.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\database\mysql.ps1 Check
```

Une nouvelle exécution de `Setup` conserve les données existantes et ajoute un créneau de 9 h à 17 h pour demain selon la date du serveur. Relancer cette commande le jour de la démo pour actualiser les disponibilités. Le menu Java utilise la date du PC. Vérifier `SELECT CURRENT_DATE;` si les dates diffèrent. La vue `progression_parcours` recalcule les pourcentages. Dans Workbench, ouvrir la connexion SkillSwap puis **Schemas → skillswap → Tables**. Faire un clic droit sur **competences** et choisir **Select Rows**. La vue se trouve dans **Views**. Éviter de projeter les empreintes de connexion en classe. La commande `Demo` est réservée au [scénario de présentation](../docs/scenario_demonstration.md) et bloque 20 SP réels dans la base locale.

Les clauses `IF NOT EXISTS` ne modifient pas la structure d'une ancienne table.

## Modèle et contraintes

| Table | Relations et contrôles principaux |
| --- | --- |
| utilisateurs | Email unique, rôle et empreinte salée au format de `Passwords.java`. |
| portefeuilles | La clé primaire référence l'utilisateur. Le déclencheur crée un portefeuille de 40 SP. Solde et points bloqués positifs ou nuls. |
| competences | Nom unique et catégorie. |
| utilisateur_competences | Association entre étudiants et compétences. Un seul niveau par utilisateur, compétence et type. |
| disponibilites | Plusieurs créneaux par utilisateur. La fin suit le début. |
| echanges | Deux utilisateurs distincts, une compétence, un statut et une compétence de retour pour un échange direct. |
| seances | Échange, numéro, enseignant, apprenant et compétence. Une séance indirecte coûte 10 SP par tranche de 30 minutes. Les deux séances directes sont gratuites. |
| transactions | Séance et portefeuilles source et destination. Un seul mouvement de chaque type par séance. |
| objectifs | Un utilisateur peut avoir plusieurs objectifs avec niveau et volume horaire. |
| parcours_apprentissage | Chaque parcours dépend d'un objectif. |
| etapes | Ordre, titre, objectif, exercice, minutes, statut, début et fin. |
| etape_competences | Libellés par étape. Aucun ajout automatique au catalogue. |
| tickets_chat | Une empreinte de ticket à usage unique par compte, expiration à 30 secondes. |
| evaluations | Séance, auteur, destinataire et note de 1 à 5. Une évaluation par auteur et par séance. |
| messages | Expéditeur, destinataire, contenu et date d'envoi. |

Les énumérations reprennent les valeurs Java. Les administrateurs sont des utilisateurs de rôle ADMIN. Les services de matching, d'authentification et de génération de parcours restent en Java.

Les services Java vérifient la maîtrise des compétences, la réciprocité, les participants, les transitions de statut et la disponibilité. Ils créent les deux séances réciproques d'un échange direct et valident la double confirmation avant transfert. Pour un échange indirect, le solde disponible diminue à la réservation et les points bloqués sont transférés à la seconde confirmation. Le DAO verrouille les portefeuilles des deux participants et l'échange avant de relire l'état. La réservation et la confirmation ont chacune leur propre transaction JDBC. Une erreur annule les écritures de l'opération.

## Pilote et connexion JDBC

Le projet conserve `javac` et Java 21. Le lanceur `run.ps1` télécharge Connector/J 8.4.0 depuis Maven Central si nécessaire et contrôle le SHA-256 avant utilisation. Pour une installation manuelle, déposer `mysql-connector-j-8.4.0.jar` dans `lib`, puis l'ajouter au classpath d'exécution. Le code source utilise les interfaces de `java.sql`.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\run.ps1 Build
java -cp "out;lib/*" Main --mysql
```

La configuration Docker par défaut fonctionne sans copier de mot de passe dans le projet. Pour un autre compte ou serveur, utiliser `Copy-Item resources\db.properties.example resources\db.properties` si ce fichier n'existe pas, puis le renseigner localement. Les variables d'environnement de même nom ont priorité sur le fichier.

| Clé | Valeur par défaut |
| --- | --- |
| DB_URL | `jdbc:mysql://localhost:3306/skillswap` |
| DB_USER | `skillswap_local` |
| DB_PASSWORD | Secret Windows du compte applicatif, uniquement pour l'URL et le compte par défaut. |

Garder `resources/db.properties` et les secrets hors de Git. L'authentification des étudiants réutilise `AuthService` et `Passwords.verify` avec PBKDF2-HMAC-SHA256, 600 000 itérations, un sel de 16 octets et une clé de 32 octets. Le script SQL vérifie le format de l'empreinte. La vérification du mot de passe a lieu en Java.

## Tests reproductibles

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\run.ps1 Test
```

Le test exécute `SmokeTest`, démarre un conteneur MySQL temporaire sur un port local aléatoire et y importe les scripts. Les tests de la console vérifient les échanges, la persistance et les erreurs attendues. Le test réimporte les scripts et vérifie les soldes de 20 et 60 SP, le transfert unique, les séances réciproques, la progression, les évaluations et les messages. Le conteneur est supprimé à la fin. Les comptes de la base persistante ne sont pas utilisés. Le [rapport des tests](../docs/rapport_tests.md) décrit les autres contrôles de concurrence, réseau, administration et IA.
