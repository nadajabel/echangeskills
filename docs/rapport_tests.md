# Rapport des tests SkillSwap

## Reproduction

La validation a utilisé Temurin **21.0.13.1**, MySQL 8.4 sous Docker, Connector/J 8.4.0 et Gson 2.13.2. La machine avait aussi un JDK 25 par défaut. Le chemin suivant est propre à ce poste. Le préfixe ne change que le terminal actif.

```powershell
$env:JAVA_HOME = "$HOME\Documents\Codex\2026-12-18\files-pasted-by-the-user-projet\java21\jdk-21.0.13.1+2"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
java -version
docker desktop start
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\run.ps1 Test
$LASTEXITCODE
```

Le code de sortie observé sur la suite finale est **0**. Le lanceur crée un conteneur temporaire, un port aléatoire sur 127.0.0.1 et un système de fichiers en mémoire. Il recharge le schéma et les données une seconde fois avant les contrôles SQL. Il arrête le conteneur de test en fin de scénario. Lancer les classes d’intégration via ce script, car certaines écrivent des données et modifient les horaires du jeu de tests.

## Résultats observés

| Test et objectif | Résultat attendu | Résultat obtenu | Statut |
|---|---|---|---|
| Compilation Java 21 | Compilation des sources et tests | javac --release 21, contrôles -Xlint:all,-classfile -Werror, sortie 0 | Réussi |
| Référence de la semaine 1 | Valider le point de départ | Les tests originaux sont passés. L’ancien scénario confirmait trop tôt. | Réussi |
| SmokeTest, calendrier | Rejeter une date hors plage, conflit, durée 0 ou 45 min, auteur non autorisé et fonds insuffisants | Refus observés, réservation valide ensuite | Réussi |
| SmokeTest, cycle financier | Une confirmation attend, deux règlent, aucun doublon | Solde 20/60, un transfert, double confirmation refusée | Réussi |
| SmokeTest, direct et annulation | Deux séances gratuites et remboursement unique de l’indirect annulé | Clôture seulement après la seconde séance, solde libéré une fois | Réussi |
| MetierTest, sécurité et matching | Sels distincts, connexion invalide refusée, classement identique | Scores 100 et 70, égalité départagée par les avis, compte inactif exclu | Réussi |
| IATest, personnalisation locale | Trois niveaux, compétences maîtrisées exclues, heures adaptées | Les contrôles de niveau, de durée et d’exclusion passent sans clé | Réussi |
| IATest, serveur HTTP simulé | Schéma JSON, contenu valide, erreurs gérées | Deux étapes de 45 min, repli sur JSON invalide, 401, 429, 503, expiration et arrêt du serveur | Réussi |
| jdbc.ps1 et TestDates | Reprises sur plusieurs JVM, refus prématuré et conflits | Séances initialement futures, puis trois dates déplacées dans la seule base jetable. Deux échanges terminés, avis et ajout en double refusés. | Réussi |
| database.sql | Vérifier douze invariants et le rejet d’un transfert en double | Douze résultats à 1 et contrôle du doublon passé après réimport | Réussi |
| ParcoursTest | Reprise, propriété, aucune recommandation inventée, progression bornée | Étape en cours retrouvée, refus d’écriture pour autrui, Omar recommandé, résultat vide si nécessaire, 0 et 100 % | Réussi |
| ReseauTest | Connexions simultanées, reprise, refus d’identité falsifiée | Aller et retour, destinataire déconnecté, ticket invalide et ticket rejoué refusés, reprise de l’historique après redémarrage | Réussi |
| ConsoleTest | Vérifier deux vrais processus network.Client | Deux connexions en direct, messages dans les deux sens et historique lu avec le menu 10 | Réussi |
| AdminTest | Inscrire, refuser les doublons, vérifier les droits | Adresse en double refusée, mauvais mot de passe refusé, étudiant exclu des opérations admin, désactivation et réactivation testées | Réussi |
| AdminTest, profils et statistiques | Modifier et relire profil, disponibilité et catalogue, afficher le tableau de bord | Relecture du nom et de la plage, ajout catalogue, menu ADMINISTRATION et quatre comptes de test | Réussi |
| AdminTest et jdbc.ps1, avis | Note de 1 à 5 après la séance et avis unique | 0 et 6 refusés, refus avant la fin et en double, moyenne obtenue 5/5 | Réussi |
| TransactionTest | Deux réservations simultanées pour les 20 SP restants | Un seul blocage, second essai refusé. Un échec SQL après écriture rétablit la réservation et le solde. Nouvel essai, un seul remboursement. | Réussi |
| DemoTest | Importer une séance passée sans changer l’horloge | Premier import 20 SP bloqués, second sans ajout, deux confirmations et zéro bloqué | Réussi |
| Installation existante | Préserver les profils et les soldes | Base migrée, 15 tables et une vue. Sara et Omar authentifiés via JDBC, 40 SP chacun, 0 bloqué, Omar 100/100. | Réussi |
| PlantUML | Rendre les trois diagrammes | Trois fichiers SVG générés avec PlantUML 1.2025.4 | Réussi |
| Contrôle local des secrets | Aucun vrai secret dans les fichiers source | Aucun motif de clé ou de mot de passe configuré détecté par la recherche ciblée | Réussi |
| Historique Git | Vérifier les anciens commits | Pas de dépôt Git présent dans le dossier fourni | Non exécuté |
| API OpenAI réelle | Vérifier la réponse d’un compte payant | Aucun appel payant autorisé ni effectué | Non exécuté |
| Premier administrateur sur la base principale | Création interactive avec un secret personnel | Le menu et les droits ont été testés dans le conteneur isolé. Aucun admin créé dans la base principale. | Non exécuté |

## Corrections en cours de validation

Les anciens tests acceptaient une confirmation anticipée. Le nouveau SmokeTest utilise une horloge injectée et l’intégration décale uniquement les séances temporaires après avoir testé le refus. La migration des avis a d’abord produit l’erreur MySQL 1064. La définition de colonne a été corrigée puis réexécutée sur base neuve et lors du réimport. La compilation du nouveau lecteur de processus a également révélé une IOException de fermeture, désormais traitée.

Les contrôles de concurrence sont des scénarios déterministes à faible charge. Ils ne mesurent pas la capacité maximale du serveur. Les tests ne constituent ni un audit exhaustif ni une évaluation pédagogique des réponses du fournisseur.
