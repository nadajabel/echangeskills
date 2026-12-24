# Soutenance en 19 étapes

## Préparer une séance déjà passée

Le soir de la démonstration ou le jour même, privilégier une base locale réservée à la présentation. Une séance passée permet de présenter le transfert en quelques minutes. Les contrôles de temps restent actifs. Cette opération est facultative, modifie le portefeuille de Sara et ne doit pas être répétée sur des données réelles.

Dans le dossier SkillSwap, exécuter les commandes de préparation suivantes.

```powershell
docker desktop start
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\database\mysql.ps1 Setup
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\run.ps1 Build
java -cp "out;lib/*" dao.InitialiserAdmin
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\database\mysql.ps1 Demo
```

L’outil administrateur se lance une fois, avant de projeter l’écran. Conserver les identifiants privés. La commande Demo ajoute un échange indirect accepté et une séance Python hier de 10 h à 11 h, sans déplacer de séance existante. Elle bloque 20 SP de Sara. Noter l’ID **H** imprimé. Si le créneau est occupé, une seconde exécution ne crée rien. Vérifier l’ID via le menu 15. Si la séance a déjà été réglée, utiliser une autre base de démonstration ou la suite Test. Ne pas modifier l’horloge du PC.

## Présenter devant le professeur

| N° | Manipulation | Point à commenter |
|---|---|---|
| 1 | `docker compose ps` | Le service MySQL doit être healthy. |
| 2 | Terminal 1, `java -cp "out;lib/*" network.Server`. Terminaux 2 et 3, `java -cp "out;lib/*" network.Client`. | Trois processus, une seule base. |
| 3 | T2, sara@test.ma. T3, omar@test.ma. Mot de passe démo commun `demo123`. | Chaque console affiche la connexion au chat. |
| 4 | Sara, choix 1. | Montrer 20 SP bloqués par H sur une base neuve. |
| 5 | Sara, 13, JavaScript, INTERMEDIAIRE, MAITRISEE. | Le catalogue et le niveau individuel ont des rôles distincts. Éviter un second ajout si déjà présent. |
| 6 | Sara, 2, Python. | Observer les propositions issues des profils réels. |
| 7 | Lire le résultat d’Omar. | Sur les données de démo, 50 + 30 + 20 = 100. |
| 8 | Sara, 3, « Apprendre Python », DEBUTANT, 4, 3 semaines. | Montrer la mention LOCAL ou API. Une clé n’est utile que pour une requête réelle autorisée. |
| 9 | Montrer Omar dans l’étape Python. | Le professeur est recherché dans la base par le code Java. |
| 10 | Sara, 5, Omar, Python, DIRECT, Java. | Une nouvelle demande **D**, indépendante du cas historique H. |
| 11 | Omar, 6, D, o. | La réponse appartient au destinataire. |
| 12 | Sara, 7, D, date vide, 09:00, 60. | Deux séances inversées de 9 h à 11 h demain pour 0 SP. Si le créneau est pris, en choisir un autre. |
| 13 | Sara, 9, ID Omar, « À demain ». Omar répond par 9. Lire via 10. | L’arrivée se voit dans l’autre terminal. |
| 14 | Sara puis Omar, 8, **H**, 1. | La première confirmation attend la seconde. D est encore dans le futur. |
| 15 | Les deux, 1 puis 12. | Après règlement de H sur une base neuve, Sara 20 SP, Omar 60 SP, aucun blocage restant. |
| 16 | Sara, 11, H, 1, 5, « Explications claires ». | Montrer la moyenne dans le profil d’Omar. |
| 17 | Sara, 4, ID du parcours, C, 1. Refaire avec T, 1. | Montrer le pourcentage des étapes achevées. |
| 18 | Omar, 0. Se connecter avec le compte administrateur, choix 7. | Les indicateurs proviennent des données enregistrées. |
| 19 | Sara, 0 puis 0. Relancer le client, se reconnecter, consulter 4, 10, 12 et 15. | Vérifier la persistance du parcours, des messages, des opérations et des séances. |

## Variante sans données de présentation

`powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\run.ps1 Test` prépare une base temporaire, effectue aussi la démonstration historique et la ferme. Les soldes de la base locale ne changent pas. Les traces « TEST OK » permettent de montrer la concurrence et le rollback, plus difficiles à reproduire manuellement.
