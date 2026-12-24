# Documentation technique

## Flux d’une commande

`Main` choisit le stockage selon l’argument `--mysql`. `Connexion.ouvrir` utilise le fichier de propriétés facultatif puis les variables du processus. Le secret Docker du profil Windows sert uniquement avec le compte et l’URL locaux par défaut. `AppController` gère la session, `ConsoleView` lit la saisie et `ParcoursController` et `AdminController` regroupent les commandes spécialisées.

`JdbcDAO.charger` reconstruit un ensemble cohérent de profils, compétences et échanges. Toutes les séances d’une lecture pointent vers les mêmes objets utilisateur. C’est important pour les contrôles de participation. La reconstruction avant chaque commande limite les états périmés entre terminaux. Elle implique un coût proportionnel à la base entière et charge les empreintes dans le processus Java. Pour un grand déploiement, remplacer cette lecture globale par des lectures ciblées derrière un service d’application.

## Évolution du schéma

La base de référence et les relations de la première semaine sont documentées dans le [guide SQL](../database/README.md). `mysql.ps1 Setup` applique les scripts dans l’ordre suivant.

| Script | Effet et justification |
|---|---|
| schema.sql | Treize tables d’origine, contraintes, index et création automatique du portefeuille. |
| migration_08.sql | `utilisateurs.actif`, statut d’échange ANNULE, indicateur `seances.annulee` incompatible avec une confirmation. |
| migration_10.sql | Durée cible, titre, texte, origine et dates des plans. Temps, objectifs, exercices et dates des étapes. `etape_competences` conserve des libellés même inconnus du catalogue. |
| migration_11.sql | `tickets_chat` stocke une empreinte à usage unique par utilisateur. Un nouveau ticket remplace l’ancien. |
| migration_12.sql | Horodatage des évaluations. La date des avis déjà présents reste inconnue. |
| seed.sql | Comptes, compétences et disponibilité de demain si absents. Les soldes et mots de passe existants sont conservés. |

La vue `progression_parcours` reste synchronisée avec les étapes. Elle calcule 100 × nombre terminé / effectif, ou zéro en l’absence d’étapes. `ParcoursDAO.avancer` applique une jointure sur le propriétaire et exclut les étapes terminées. Une adaptation garde l’ancien parcours et génère une nouvelle version à partir du même objectif, du profil courant et des nouvelles contraintes de temps.

## Règles financières

1. `EchangeService.creer` contrôle les étudiants, les compétences et la réciprocité. Seul le destinataire répond à une demande en attente.
2. `AppController.modifier` attend les réponses de la console avant de prendre les verrous. `JdbcDAO.verrouiller` lit les utilisateurs et portefeuilles dans l’ordre des identifiants, puis l’échange, avec FOR UPDATE. Le contrôleur recharge les données sous ces verrous.
3. Chaque intervalle est fermé à gauche et ouvert à droite. Une séance peut commencer précisément à la fin d’une autre. La durée est un multiple de 30 minutes entre 30 et 1 440. Chaque participant doit couvrir la totalité du créneau. Un direct exige deux créneaux consécutifs de même durée. Le destinataire enseigne d’abord la compétence demandée, puis le demandeur enseigne en retour.
4. Un indirect de m minutes coûte 10 × (m / 30) SP. À la réservation, disponible diminue et bloqué augmente. À l’annulation avant le début, le mouvement inverse restitue les points. À la deuxième confirmation après la fin, bloqué diminue et le professeur reçoit les points. Un direct ne touche aucun portefeuille.
5. Le stockage de la séance, les soldes, le statut et le journal sont validés ensemble. Toute exception métier ou SQL déclenche un rollback. Une clé unique sur le couple séance et type de transaction interdit les doublons. Les confirmations de la séance 1 et de la séance 2 sont indépendantes.

L’objet `Seance` porte séparément les deux confirmations, la fin et l’annulation. `statut()` en déduit l’état affiché. Le type ANNULE est ajouté à l’échange afin de conserver l’historique. Les classes techniques et le ticket réseau ne représentent aucune compétence supplémentaire.

## Matching et avis

Le barème du prototype est conservé. Pour être retenu, un candidat actif doit maîtriser la compétence, ce qui apporte 50 points. La réciprocité apporte 30 points. Un créneau déclaré ayant encore au moins 30 minutes apporte 20 points. La moyenne des évaluations reçues départage les ex æquo, puis le nom assure un ordre stable. Le niveau du professeur est affiché. Aucun établissement n’existe dans les profils.

Le menu 2 permet aussi d’identifier des candidats sans disponibilité. Les recommandations d’étape recherchent un libellé identique sans tenir compte de la casse, limitent la sélection à trois étudiants avec disponibilités et n’inventent aucun professeur. Le score indique une possibilité. Le contrôle définitif des deux agendas et des chevauchements est effectué à la réservation. Chaque avis requiert un participant, son partenaire, une séance terminée, une note de 1 à 5 et un commentaire. La contrainte unique bloque un second avis du même auteur pour la même séance.

## Parcours et confidentialité

Le contrat `IAClient.Demande` limite les données à l’objectif, au niveau, au temps et aux noms de compétences du profil. `OpenAIClient` appelle [Responses](https://developers.openai.com/api/docs/quickstart) via HttpClient. `text.format` utilise un [schéma JSON strict](https://developers.openai.com/api/docs/guides/structured-outputs), avec stockage de réponse désactivé par `store=false`. L’adresse réelle autorisée est l’URL HTTPS officielle. Une autre implémentation de `IAClient` peut être injectée dans `AgentIA`.

La validation vérifie l’état completed, le contenu texte, 2 à 12 étapes, les champs, les durées positives, les longueurs et le nombre de compétences. L’ordre des éléments détermine leur numéro. Le total est calculé en Java. Les erreurs d’accès, de quota, de délai, de format et de disponibilité renvoient vers le mode local avec une raison lisible. L’agent n’a aucune référence aux DAO, aux portefeuilles ou à l’administration. Le filtre de texte libre est une précaution. Ne jamais communiquer une donnée confidentielle dans l’objectif.

## Réseau

Le serveur écoute sur la boucle locale, par défaut sur le port 5050. Le client JDBC s’authentifie localement. L’empreinte du mot de passe est vérifiée avant l’émission d’un ticket aléatoire de 32 octets. Seule l’empreinte du ticket est persistée. Le serveur le consomme sous verrou pendant ses 30 secondes de validité. Aucun mot de passe étudiant ne circule dans le protocole TCP.

Le client transmet le ticket par `writeUTF`, puis des couples `writeLong(destinataire)` et `writeUTF(contenu)`. Le serveur déduit l’auteur de sa session, vérifie les deux comptes actifs, enregistre le message et tente la livraison. Une écriture synchronisée évite le mélange des trames. La réponse OK confirme l’enregistrement. Les messages sont limités à 2 000 caractères. Les connexions ont leur propre thread virtuel et chaque opération JDBC ouvre puis ferme sa connexion. Un seul terminal reçoit le direct pour un compte donné. Le menu 10 lit le même historique JDBC dans les deux modes de transport.

Le protocole local n’utilise pas TLS. Les clients accèdent eux-mêmes à MySQL. Ne pas exposer la base, les tickets ou le serveur sur Internet. Stocker les secrets hors du projet et protéger le compte Windows. Les comptes de démo sont publics. Une machine multiutilisateur nécessiterait une frontière de confiance différente.

## Références UML

- [Classes principales](uml/diagramme_classes.puml) et [rendu SVG](uml/diagramme_classes.svg)
- [Acteurs](uml/diagramme_cas_utilisation.puml) et [rendu SVG](uml/diagramme_cas_utilisation.svg)
- [Scénario d’échange](uml/diagramme_sequence.puml) et [rendu SVG](uml/diagramme_sequence.svg)

Les diagrammes décrivent le modèle métier. Les liens historiques portefeuille–transaction et séance–transaction sont matérialisés en base par les clés étrangères. Le record Java Transaction expose les noms pour l’affichage. Les contrôles ADMIN reposent sur le rôle du profil chargé et une seconde vérification en base.
