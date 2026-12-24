# Utiliser SkillSwap

## Se connecter

Démarrer l’application avec le [guide Windows](../README.md). Le bandeau [MySQL] confirme le mode persistant. Pour s’inscrire, saisir I au champ email, puis nom, adresse unique et mot de passe de 8 à 256 caractères. La saisie est masquée dans un terminal interactif. Revenir à l’écran de connexion et saisir ses identifiants. Chaque nouveau compte étudiant commence à 40 SP. Le choix 0 déconnecte, puis 0 au champ email ferme la console.

## Menu étudiant

| Choix | Action | Ce qu’il faut saisir ou vérifier |
|---|---|---|
| 1 | Profil | Solde disponible, montant bloqué, rôle, avis, créneaux et compétences. |
| 2 | Matching | ID de la compétence. Les résultats indiquent le score, le type proposé, le niveau, les avis et les créneaux. |
| 3 | Génération | Objectif pédagogique, niveau, heures par semaine et nombre facultatif de semaines. Les compétences proviennent du profil. Lire l’origine du résultat. |
| 4 | Parcours | Choisir son parcours par ID. C commence une étape, T la termine, R liste le travail restant, A crée une version adaptée et 0 revient au menu. |
| 5 | Demande | ID du partenaire, ID de la compétence à apprendre, DIRECT ou INDIRECT. En direct, préciser le savoir proposé en retour. |
| 6 | Réponse | Le destinataire sélectionne la demande et saisit o ou n. |
| 7 | Réservation | Le demandeur sélectionne une demande acceptée, une date, une heure et une durée en minutes par séance. |
| 8 | Confirmation | Après la fin, saisir l’ID d’échange puis le numéro 1 ou 2. Chaque participant confirme une seule fois. |
| 9 et 10 | Discussion | Saisir l’identifiant du destinataire puis le message. Relire l’historique même si l’autre étudiant était absent. |
| 11 | Évaluation | Séance terminée, numéro, note de 1 à 5, commentaire non vide. Le destinataire est déduit automatiquement. |
| 12 | Historique financier | Vérifier les mouvements BLOCAGE, TRANSFERT et REMBOURSEMENT. |
| 13 | Ajouter une compétence | ID du catalogue, DEBUTANT, INTERMEDIAIRE ou AVANCE, puis MAITRISEE ou RECHERCHEE. |
| 14 | Ajouter une disponibilité | Date AAAA-MM-JJ, début HH:mm, fin HH:mm le même jour. Une date vide signifie demain. |
| 15 | Mes séances | Repérer l’échange, le numéro de séance, l’horaire et sa propre confirmation. |
| 16 | Annuler | Sélectionner l’échange et saisir o avant le premier début. Les deux séances d’un direct sont annulées ensemble. |
| 17 et 18 | Identité et demandes | Modifier son nom ou consulter les demandes envoyées et reçues. |

### Exemple de portefeuille

Sara réserve 60 minutes de Python. Ses 40 SP se répartissent en 20 disponibles et 20 bloqués. Une annulation autorisée rétablit 40 disponibles et zéro bloqué. Si la séance a lieu, la première confirmation ne déplace aucun point. Après la seconde, Sara conserve 20 SP et Omar passe de 40 à 60 SP.

### Parcours et données privées

Saisir seulement un objectif pédagogique. Ne jamais coller une conversation, un secret ou une donnée personnelle. L’application propose un parcours local en l’absence de clé, en cas de refus ou d’échec du fournisseur. Les recommandations proviennent des comptes réels. Pour lancer une demande, noter l’ID de l’étudiant et de la compétence puis utiliser 5.

## Menu administrateur

Le premier compte est créé séparément selon le [README](../README.md). Se connecter avec son email. Le menu 1 permet une recherche par nom ou email. Entrée affiche tout. Indiquer un ID puis A ou D pour réactiver ou désactiver un étudiant. Le menu 2 liste le catalogue puis permet de créer une compétence avec 0 ou de modifier son nom et sa catégorie par ID. Les menus 3 à 6 présentent les échanges, séances, transactions et avis. Le menu 7 calcule les statistiques. Le menu 0 ferme la session. Aucun compte ni mouvement n’est supprimé.

## Voir les lignes dans Workbench

Ouvrir la connexion **SkillSwap**, dérouler **Schemas → skillswap → Tables** et faire un clic droit sur une table, puis **Select Rows**. Le SQL affiché est généré par Workbench. Pour les comptes, afficher seulement les colonnes utiles en classe.

```sql
SELECT id, nom, email, `role`, actif FROM skillswap.utilisateurs;
SELECT * FROM skillswap.progression_parcours;
```
