# SkillSwap

**Échanger une heure de Python contre un cours de Java, ou rémunérer l’enseignant en SkillPoints.** SkillSwap permet de trouver un partenaire, de réserver des séances et de suivre un parcours personnel avec l’application JavaFX ou la console.

Le projet utilise Java 21, MySQL 8.4, JDBC et des sockets TCP locales. Le menu en mémoire reste disponible. La démonstration complète utilise MySQL.

## Application de bureau JavaFX

Sous Windows x64, installer Git, un JDK 21 ou supérieur et Docker Desktop en mode conteneurs Linux. Lancer Docker Desktop. Le premier démarrage télécharge les bibliothèques depuis Maven Central et l’image MySQL depuis Docker Hub si nécessaire.

```powershell
git clone https://github.com/nadajabel/echangeskills.git
Set-Location echangeskills
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\desktop.ps1 Shortcuts
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\desktop.ps1 Demo
```

Cliquer sur **Sara**, puis sur **Autre fenêtre → Omar** pour tester les échanges. **Coach** permet de découvrir l’administration. La démo utilise une base isolée qui disparaît à la fermeture de sa dernière fenêtre. Pour la relancer, double-cliquer sur **SkillSwap Demo**. Les raccourcis sont générés localement.

Pour conserver les données, initialiser la base avec la commande `Setup` ci-dessous, puis ouvrir le raccourci **SkillSwap**.

Voir le [guide illustré de l’application](docs/javafx.md) ou ouvrir [le parcours de test interactif](docs/SkillSwap-Walkthrough.html) dans un navigateur depuis le dossier local. La console reste indépendante de JavaFX.

## Démarrage dans VS Code

Ouvrir le dossier du dépôt qui contient `run.ps1` et `compose.yaml`, puis y ouvrir un terminal PowerShell.

Prérequis Windows : Docker Desktop en mode conteneurs Linux, JDK 21 ou supérieur et accès à Maven Central si des pilotes manquent. Pour le premier lancement de la journée, exécuter chaque ligne et attendre son résultat.

```powershell
java -version
javac -version
docker desktop start
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\database\mysql.ps1 Setup
docker compose ps
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\run.ps1 MySQL
```

Attendre **healthy** puis le bandeau **[MySQL]**. `Setup` conserve le volume, applique le schéma et les migrations, insère les données manquantes et ajoute les disponibilités de demain pour les comptes de démonstration. Aucune commande de réinitialisation du volume n’est nécessaire. Pour relancer un conteneur déjà configuré, `docker compose up -d --wait mysql` suffit.

| Compte | Mot de passe de démonstration | Maîtrise | Recherche |
|---|---|---|---|
| sara@test.ma | demo123 | Java | Python |
| omar@test.ma | demo123 | Python | Java |

À l’écran de connexion, **I** crée un compte étudiant et **0** quitte le programme. Avec Sara, entrer **2** puis l’ID de Python. Avec les créneaux de démo, Omar apparaît à 100/100 en échange direct. Pour une présentation complète, suivre le [scénario en 19 étapes](docs/scenario_demonstration.md).

## Choisir Java 21

Si la commande affiche Java 17, sélectionner un JDK installé dans le terminal courant. Adapter le chemin si nécessaire. Aucune variable globale n’est modifiée.

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-21'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
java -version
javac -version
```

Le JDK 25 déjà installé sur le PC sait cibler Java 21 avec `--release 21`. Les tests de la semaine 2 ont aussi été lancés sous un JDK 21 portable. Pour le réutiliser sur ce poste, le dossier est indiqué dans le [rapport de tests](docs/rapport_tests.md).

## Compilation et tests

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\run.ps1 Build
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\run.ps1 Test
```

`Build` prépare Gson 2.13.2 pour le JSON et Connector/J 8.4.0 pour MySQL. Le lanceur vérifie les sommes SHA-256. `Test` utilise une base jetable sur un port local aléatoire. L’API IA y est simulée. Attendre les lignes `TEST OK` et vérifier `$LASTEXITCODE`, qui doit valoir 0. Les résultats détaillés figurent dans le [rapport](docs/rapport_tests.md).

Compilation manuelle après téléchargement des deux bibliothèques dans `lib`.

```powershell
$files = (Get-ChildItem -Recurse src -Filter *.java).FullName
javac --release 21 -encoding UTF-8 -cp "lib/*" -d out $files
java -cp "out;lib/*" Main --mysql
```

Pour une démonstration locale sans base, exécuter `powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\run.ps1 Memory`. Dans ce mode les changements sont perdus à la fermeture. L’administration et le réseau nécessitent MySQL.

## Messagerie dans trois terminaux

Lancer `Build` une fois, puis ouvrir trois terminaux dans le même dossier. Laisser le premier ouvert.

| Terminal | Commande | Utilisation |
|---|---|---|
| 1 | `java -cp "out;lib/*" network.Server` | Serveur sur la boucle locale, port 5050 |
| 2 | `java -cp "out;lib/*" network.Client` | Connexion de Sara |
| 3 | `java -cp "out;lib/*" network.Client` | Connexion d’Omar |

Le client ouvre le même menu que `Main --mysql`. Choisir **9** pour envoyer un message et **10** pour lire l’historique. Pour changer de port, exécuter par exemple `$env:SKILLSWAP_PORT='5051'` dans les trois terminaux avant le démarrage. Utiliser Ctrl+C pour arrêter le serveur. En son absence, les messages sont enregistrés via JDBC et restent consultables. Se reconnecter pour reprendre le direct.

## Configuration locale

- **JDBC** utilise `jdbc:mysql://localhost:3306/skillswap` et le secret Windows existant. Pour une autre installation, voir [le guide MySQL](database/README.md). Les variables `DB_URL`, `DB_USER` et `DB_PASSWORD` priment sur `resources/db.properties`.
- **Administration** après `Build` et `Setup`, le responsable de la base lance une seule fois `java -cp "out;lib/*" dao.InitialiserAdmin` depuis un terminal interactif. Fournir un nouveau compte et un mot de passe privé d’au moins 12 caractères. Aucune identité administrateur prédéfinie. Réserver cet outil au propriétaire du poste.
- **IA** fonctionne localement par défaut. Le choix **3** propose OpenAI si une clé est configurée. L’envoi payant exige un accord à chaque génération. Pour cette session PowerShell, saisir une clé en entrée masquée sans la coller dans une commande.

```powershell
$env:AI_API_URL = 'https://api.openai.com/v1/responses'
$env:AI_MODEL = 'gpt-5.4-mini'
$env:AI_API_KEY = [System.Net.NetworkCredential]::new('', (Read-Host 'Cle API' -AsSecureString)).Password
try { java -cp "out;lib/*" Main --mysql } finally { Remove-Item Env:AI_API_KEY -ErrorAction SilentlyContinue }
```

`resources/ai.env.example` documente les noms des variables. L’application n’ouvre pas automatiquement de fichier .env. Voir la [documentation officielle des sorties structurées](https://developers.openai.com/api/docs/guides/structured-outputs) et la [fiche du modèle](https://developers.openai.com/api/docs/models/gpt-5.4-mini). La disponibilité d’un modèle dépend du compte. Aucun appel facturé n’a été utilisé pour les tests.

## Organisation

```text
SkillSwap/
├── src/
│   ├── Main.java
│   ├── controller/   AppController, ParcoursController, AdminController
│   ├── view/         ConsoleView
│   ├── model/        profils, échanges, séances, parcours et portefeuilles
│   ├── service/      authentification, matching, règles métier, IA, administration
│   ├── dao/          mémoire, connexion JDBC et DAO spécialisés
│   ├── network/      Server, ClientHandler, Client
│   ├── enums/        rôles, types, niveaux et statuts
│   ├── exception/    erreurs métier
│   └── utils/        hachage
├── database/         schéma, migrations 08/10/11/12, démo, vérifications
├── resources/        exemples de configuration
├── lib/              dépendances locales
├── tests/            programmes Java, contrôles SQL et scénario PowerShell
├── docs/             rapports, guides et UML
├── out/              compilation
├── compose.yaml
└── run.ps1
```

## Dépannage rapide

| Symptôme | Action |
|---|---|
| `08S01` ou `dockerDesktopLinuxEngine` absent | Démarrer Docker Desktop, attendre son moteur Linux, relancer `Setup` et vérifier `docker compose ps`. |
| Colonne inconnue ou table absente | Appliquer `Setup` depuis la version actuelle. |
| Chemin `SkillSwap\EchangeSkills\SkillSwap` introuvable | Le terminal est déjà dans le bon dossier. |
| Classe Gson ou pilote absent | Relancer `Build` puis inclure `lib/*` dans le classpath. |
| Créneau indisponible | Vérifier les deux profils, les réservations, la durée et la date serveur. En direct, réserver deux durées contiguës. |
| Pas d’affichage immédiat du message | Vérifier le port et le serveur, puis reconnecter les deux comptes. |
| Confirmer est refusé | Attendre la fin réelle. Pour la soutenance, utiliser uniquement la [séance de démonstration](docs/scenario_demonstration.md). |
| Tables invisibles dans Workbench | Ouvrir **SkillSwap → Schemas → skillswap → Tables**, dérouler la flèche et faire un clic droit sur **competences → Select Rows**. |

## Pour approfondir

[Rapport du projet](docs/rapport_projet.md) · [Guide étudiant et administrateur](docs/guide_utilisateur.md) · [Architecture et sécurité](docs/documentation_technique.md) · [Notions de Java avancé](docs/notions_java_avance.md) · [Journal des jours 8 à 14](docs/journal.md) · [Inventaire des fichiers](docs/fichiers.md)
