# Java avancé — repères pour l’oral

Les extraits abrégés correspondent au code de `src`. Ouvrir chaque méthode dans VS Code pour montrer le contexte et les contrôles associés.

| Notion | Classe et méthode | Exemple | Utilité et explication à donner |
|---|---|---|---|
| Enum | EchangeService.reserver | `TypeEchange.DIRECT` | Le compilateur limite les types possibles. Un direct réserve deux séances. |
| Record | MatchResult.details | `record MatchResult(Utilisateur candidat, int score, TypeEchange type)` | Chaque résultat transporte le partenaire, son score et une proposition sans écrire trois accesseurs. |
| Généricité | MemoryDAO.findById | `Optional<T> findById(ID id)` | Une même implémentation stocke les étudiants et les compétences avec un type vérifié à la compilation. |
| Interface fonctionnelle | CalculScore.calculer, MatchingService.rechercherPartenaires | `CalculScore calcul = (a, b) -> …` | La règle de score est séparée du filtrage des candidats. |
| Classe anonyme | MatchingService.rechercherPartenaires | `new Comparator<>() { … }` | Le comparateur local ordonne les résultats par score décroissant sans classe séparée. |
| Lambda | EchangeService.verifier | `x -> x.contient(d, minutes)` | Chaque plage est consultée jusqu’à trouver celle couvrant la séance. |
| Référence de méthode | EchangeService.confirmer | `allMatch(Seance::estTerminee)` | On clôt l’échange quand toutes ses séances sont terminées. |
| Stream | AgentIA.noms | `.map(c -> c.competence().nom()).distinct()` | On extrait les noms utiles et on évite les répétitions. |
| Collectors | AdminService.statistiques | `Collectors.groupingBy(e -> e.type, Collectors.counting())` | Un seul regroupement calcule les effectifs directs et indirects. La moyenne des avis utilise averagingInt. |
| Optional | AuthService.login | `.findFirst()` | Un échec de connexion est une absence prévue. Le contrôleur gère explicitement ce cas. |
| Parallélisme | MatchingService.rechercherPartenaires | `candidats.parallelStream()` | Les profils sont déjà chargés. Les threads calculent les scores sans partager une requête JDBC. |
| Exceptions | EchangeService.confirmer | `throw new MetierException("Seance pas encore finie")` | Une erreur de calendrier interrompt l’opération et déclenche un rollback si nécessaire. |
| JDBC | JdbcDAO.lire, transaction | `db.prepareStatement(sql)`, `db.commit()` | Les paramètres sont liés. Le transfert et son historique deviennent visibles ensemble. |
| Sockets | Server.ecouter, Client.envoyer | `serveur.accept()`, `out.writeUTF(texte)` | Un client attend une réponse, un autre peut recevoir un message en direct. |
| Multithreading | Server.ecouter, Client | `Executors.newVirtualThreadPerTaskExecutor()` | Attendre une trame sur une socket ne bloque pas l’accueil des autres étudiants. |
| Collections | Server, ClientHandler.run | `enLigne.remove(id, this)` | La suppression conditionnelle dans la ConcurrentHashMap préserve une session plus récente. Les étapes utilisent List et les compétences générées un ensemble ordonné. |

Pour montrer la différence entre parallélisme et concurrence, comparer le test `MetierTest` qui classe les mêmes profils de deux façons, et `TransactionTest` qui confronte deux réservations au même solde.
