# Rapport du projet SkillSwap

## 1. Problématique

Un étudiant peut avoir besoin d’un cours de Python sans connaître de professeur disponible. Il peut aussi maîtriser Java alors que son partenaire préfère recevoir des points. SkillSwap donne aux deux parties le choix entre un échange de temps et une rémunération en SkillPoints. La question centrale est de conserver une trace fiable de ce qui a été convenu et de ce qui a réellement été effectué.

## 2. Point de départ

La validation initiale a confirmé la compilation sur Java 21, les comptes Sara et Omar, le stockage JDBC dans 13 tables, le matching, les réservations fixes, le blocage et le transfert. La première version autorisait une confirmation avant la fin. Elle ne remboursait pas les annulations. L’utilisateur ne pouvait pas s’inscrire, éditer ses créneaux ou administrer le catalogue. Le parcours était construit par règles simples et le serveur TCP répétait un message. Le [journal de réalisation](journal.md) retrace les évolutions.

## 3. Choix de conception

Nous avons gardé la console, les services métier, les DAO en mémoire et le lancement direct par javac. Les données du menu proviennent de MySQL lorsque le mode persistant est actif. Les clés étrangères lient les opérations à une séance et à des portefeuilles. Le verrouillage évite qu’une même réserve de points soit utilisée par deux demandes concurrentes.

Le plan d’apprentissage tient compte du niveau, des compétences et du rythme. La génération est déléguée à un client HTTP optionnel. Une réponse doit passer une validation avant d’être enregistrée. Pour orienter l’étudiant vers un professeur, le programme recherche les compétences des comptes actifs. Les recommandations restent vérifiables en base.

Le serveur local utilise des threads virtuels Java 21 pour attendre les messages de plusieurs élèves. Un ticket relie chaque connexion à un utilisateur authentifié. La consultation des anciens messages reste possible si le serveur n’est pas disponible.

## 4. Résultats

Sur les comptes fournis, Sara et Omar peuvent échanger directement avec un score de 100 lorsque le créneau est disponible. Une séance indirecte de 60 minutes entraîne un blocage de 20 SP. Les tests vérifient aussi le cas où une erreur SQL survient après les premières écritures. Les soldes et la séance sont alors restaurés ensemble. Voir le [rapport d’essais](rapport_tests.md).

## 5. Limites et suite

Le déploiement prévu est un poste universitaire de confiance avec une base locale. L’accès aux identifiants MySQL donne des possibilités supérieures à celles d’un étudiant dans le menu. Une diffusion à plusieurs ordinateurs nécessiterait d’héberger les DAO côté serveur et de chiffrer le transport. Le système ne prévoit pas d’arbitrage de litiges après le début d’une séance. Il n’envoie pas de mail de récupération et ne génère pas de certificat. La validation pédagogique d’une réponse réelle et la mesure à grande échelle restent à conduire.

## 6. Annexes

[Guide de démonstration](scenario_demonstration.md) · [Architecture](documentation_technique.md) · [Notions de Java avancé](notions_java_avance.md) · [Fichiers](fichiers.md)

[Classes](uml/diagramme_classes.svg) · [Cas d’utilisation](uml/diagramme_cas_utilisation.svg) · [Séquence](uml/diagramme_sequence.svg)
