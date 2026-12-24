# SkillSwap pour Windows

Les deux raccourcis du dossier SkillSwap ouvrent la même application JavaFX en français.

| Raccourci | Connexion | Conservation des données |
|---|---|---|
| SkillSwap Demo | Cliquer sur Sara, Omar ou Coach | Base temporaire, supprimée après fermeture de la dernière fenêtre de cette démo |
| SkillSwap | Saisir son adresse et son mot de passe, ou créer un compte | Base habituelle du projet, visible dans Workbench |

Dans la démo, utiliser **Autre fenêtre** pour ouvrir un second profil sur la même base. Relancer le raccourci de démo crée une session séparée. Utiliser la flèche circulaire en haut à droite ou F5 pour voir les modifications d’un autre profil. Les messages arrivent en direct.

![Accueil de Sara](javafx-accueil.png)

## Premier essai

1. Ouvrir **SkillSwap Demo**. Attendre le démarrage de MySQL, puis cliquer sur **Sara**. Elle a 20 SP disponibles et 20 SP réservés à une séance passée.
2. Cliquer sur **Autre fenêtre**, puis sur **Omar**. Laisser les deux fenêtres ouvertes.
3. Dans la fenêtre de Sara, ouvrir **Messages**, sélectionner Omar et envoyer « Bonjour Omar ». Vérifier l’arrivée dans **Messages** chez Omar. Les échanges restent consultables après déconnexion.
4. Chez Sara, cliquer sur **Accueil → Créer un parcours**. Conserver les valeurs proposées, puis cliquer sur **Créer le parcours**. Commencer et terminer la première étape. La progression doit atteindre 33 %. Cliquer sur **Adapter** pour enregistrer une seconde version. La liste du haut permet de revenir à la première.
5. Dans **Mon profil**, ajouter une compétence, un créneau ou modifier le nom. Vérifier les changements après actualisation.

## Réservation et remboursement

1. Chez Sara, choisir **Partenaires → Python → Proposer un échange**. Pour tester un échange direct, proposer Java et envoyer la demande.
2. Chez Omar, ouvrir **Échanges** puis accepter. Chez Sara, actualiser **Échanges**, cliquer sur **Réserver** et choisir demain à 09:00 pour 60 minutes. Deux séances consécutives apparaissent sans déduction de points.
3. Répéter la demande avec **Avec points**. Après acceptation, essayer demain à 09:30. Le conflit doit empêcher la réservation. Choisir ensuite 11:00 et 30 minutes.
4. Vérifier **Portefeuille** chez Sara. Elle a 10 SP disponibles et 30 bloqués. Dans **Séances**, annuler uniquement la réservation de 30 minutes. Vérifier le remboursement de 10 SP.

## Paiement et avis

1. Choisir la séance passée de Python marquée **À confirmer**. Cliquer sur **Confirmer la séance** chez Sara. Les points restent bloqués.
2. Faire de même chez Omar. Actualiser les portefeuilles. Sara a 20 SP disponibles, Omar 60, et le montant bloqué est nul si la réservation payante précédente a été annulée.
3. Chez Sara, actualiser **Séances → Donner un avis**, sélectionner une note et rédiger un commentaire. Chez Omar, consulter la moyenne dans **Mon profil**.
4. Ouvrir une autre fenêtre et choisir **Coach**. Tester la recherche d’utilisateurs, la désactivation et la réactivation d’un compte de test, le catalogue, les statistiques et le suivi de l’activité.

## Données et démarrage

La démo fonctionne en local et désactive le fournisseur IA externe. En mode habituel, l’envoi à OpenAI est facultatif et nécessite la configuration décrite dans le README et un consentement explicite dans le formulaire. Les appels externes peuvent être facturés.

Pour le mode habituel, les identifiants de démonstration d’origine sont sara@test.ma et omar@test.ma avec le mot de passe demo123 si les comptes de départ sont inchangés. Le profil Coach en un clic est réservé à la démo isolée. L’administration de la base habituelle utilise le compte initialisé par son responsable.

Dans Workbench, développer **Schemas → skillswap → Tables**, faire un clic droit sur une table telle que **seances**, puis choisir **Select Rows**. Les actions de la démo isolée n’apparaissent pas dans cette connexion.

## Commandes facultatives

Windows x64, JDK 21 ou supérieur et Docker Desktop sont nécessaires pour la démo. Les bibliothèques OpenJFX 21.0.7 sont vérifiées et conservées sous lib/javafx. Les raccourcis sont propres au chemin de ce PC. Après un déplacement, les recréer avec la première commande. La dernière commande teste les contrôles JavaFX avec une base jetable.

~~~powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\desktop.ps1 Shortcuts
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\desktop.ps1 Demo
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\desktop.ps1 Start
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\desktop.ps1 Test
~~~
