# Inventaire de la semaine 2

Le dossier fourni ne comporte pas de dépôt Git. Cet inventaire compare les fichiers présents au démarrage et les interventions réalisées. Les chemins sont relatifs à SkillSwap. Les noms de classe du tableau désignent les fichiers .java correspondants.

## Créations

| Répertoire | Fichiers |
|---|---|
| src/controller | AdminController, ParcoursController |
| src/dao | AdminDAO, ChatDAO, InitialiserAdmin, ParcoursDAO |
| src/service | AdminService, IAClient, OpenAIClient |
| database | migration_08.sql, migration_10.sql, migration_11.sql, migration_12.sql, demo_seance.sql |
| resources | ai.env.example |
| tests | AdminTest, ConsoleTest, DemoTest, IATest, MetierTest, ParcoursTest, ReseauTest, TestDates, TransactionTest |
| docs | rapport_projet.md, documentation_technique.md, guide_utilisateur.md, rapport_tests.md, notions_java_avance.md, scenario_demonstration.md, journal.md, fichiers.md |
| docs/uml | diagramme_classes, diagramme_cas_utilisation, diagramme_sequence, chacun en .puml et .svg |
| lib | gson-2.13.2.jar, dépendance locale téléchargée et ignorée par Git |

## Modifications fonctionnelles et documentation

| Répertoire | Fichiers |
|---|---|
| Racine | README.md, run.ps1, .gitignore |
| src/controller | AppController |
| src/dao | JdbcDAO |
| src/enums | Statut |
| src/model | Disponibilite, Echange, Etape, Evaluation, Objectif, ParcoursApprentissage, Seance, Utilisateur |
| src/network | Server, Client, ClientHandler |
| src/service | AgentIA, AuthService, CommunicationService, EchangeService, MatchingService, MatchResult |
| src/view | ConsoleView |
| database | mysql.ps1, queries_test.sql, README.md |
| resources | README.txt |
| tests | SmokeTest.java, jdbc.ps1 |

## Présentation et conservation

Les sources Java et les tests sont passés par google-java-format. Les autres classes existantes concernées uniquement par la présentation sont Main, CompetenceDAO, Connexion, GenericDAO, MemoryDAO, UtilisateurDAO, Niveau, Role, StatutEtape, TypeCompetence, TypeEchange, TypeTransaction, MetierException, Administrateur, Competence, Message, Portefeuille, Transaction, UtilisateurCompetence, CalculScore et Passwords.

Le schéma initial, seed.sql, compose.yaml, tests/database.sql, db.properties.example et le pilote MySQL restent disponibles. Les fichiers de configuration privés n’ont pas été intégrés. Les classes compilées dans out sont régénérables. Le JDK portable, PlantUML et le formateur sont en dehors du projet. Aucun commit ni envoi vers GitHub.
