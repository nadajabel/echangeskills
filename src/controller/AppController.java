package controller;

import dao.*;

import enums.*;

import model.*;

import service.*;

import view.ConsoleView;

import java.sql.SQLException;
import java.time.*;
import java.util.*;

public class AppController {
    private final ConsoleView v = new ConsoleView();
    private final JdbcDAO db;
    private UtilisateurDAO users = new UtilisateurDAO();
    private CompetenceDAO skills = new CompetenceDAO();
    private EchangeService exchanges = new EchangeService();
    private final CommunicationService chat = new CommunicationService();
    private final List<Echange> demandes = new ArrayList<>();
    private final ParcoursController parcours;
    private Utilisateur courant;

    public AppController(JdbcDAO db) {
        this.db = Objects.requireNonNull(db);
        parcours = new ParcoursController(v, db);
    }

    public AppController() {
        db = null;
        parcours = new ParcoursController(v, null);
        var java = new Competence(1L, "Java", "Programmation");
        var python = new Competence(2L, "Python", "Programmation");
        var js = new Competence(3L, "JavaScript", "Web");
        for (var c : List.of(java, python, js)) skills.save(c.id(), c);
        var sara = new Utilisateur(1L, "Sara", "sara@test.ma", "demo123", Role.ETUDIANT);
        var omar = new Utilisateur(2L, "Omar", "omar@test.ma", "demo123", Role.ETUDIANT);
        sara.ajouterCompetence(
                new UtilisateurCompetence(java, Niveau.AVANCE, TypeCompetence.MAITRISEE));
        sara.ajouterCompetence(
                new UtilisateurCompetence(python, Niveau.DEBUTANT, TypeCompetence.RECHERCHEE));
        omar.ajouterCompetence(
                new UtilisateurCompetence(python, Niveau.AVANCE, TypeCompetence.MAITRISEE));
        omar.ajouterCompetence(
                new UtilisateurCompetence(java, Niveau.DEBUTANT, TypeCompetence.RECHERCHEE));
        var debut = LocalDate.now().plusDays(1).atTime(9, 0);
        for (var u : List.of(sara, omar)) {
            u.ajouterDisponibilite(new Disponibilite(debut, debut.plusHours(8)));
            users.save(u.getId(), u);
        }
    }

    private void actualiser() throws SQLException {
        users = new UtilisateurDAO();
        skills = new CompetenceDAO();
        demandes.clear();
        db.charger(users, skills, demandes);
        exchanges = new EchangeService(demandes);
        if (courant != null) {
            courant = users.findById(courant.getId()).filter(Utilisateur::actif).orElse(null);
            if (courant == null) {
                deconnecter();
                throw new IllegalArgumentException("Compte desactive");
            }
        }
    }

    private long nombre(String p) {
        return Long.parseLong(v.lire(p));
    }

    private int entier(String p) {
        return Integer.parseInt(v.lire(p));
    }

    private Utilisateur user() {
        return users.findById(nombre("ID utilisateur : "))
                .filter(Utilisateur::etudiantActif)
                .orElseThrow();
    }

    private Competence skill() {
        skills.findAll().forEach(c -> v.afficher(c.id() + " - " + c.nom()));
        return skills.findById(nombre("ID competence : ")).orElseThrow();
    }

    private boolean participe(Echange e) {
        return e.demandeur == courant || e.destinataire == courant;
    }

    private Echange trouver(long id) {
        return demandes.stream()
                .filter(this::participe)
                .filter(e -> e.id == id)
                .findFirst()
                .orElseThrow();
    }

    private void afficherDemandes() {
        demandes.stream()
                .filter(this::participe)
                .forEach(
                        e ->
                                v.afficher(
                                        e.id
                                                + " : "
                                                + e.demandeur.getNom()
                                                + " -> "
                                                + e.destinataire.getNom()
                                                + " "
                                                + e.competence.nom()
                                                + " "
                                                + e.type
                                                + " "
                                                + e.getStatut()));
    }

    private Echange demande() {
        afficherDemandes();
        return trouver(nombre("ID echange : "));
    }

    @FunctionalInterface
    private interface Modification {
        void appliquer(Echange e) throws SQLException;
    }

    // Saisir les réponses avant la transaction pour ne pas bloquer l'autre console.
    private void modifier(Echange choix, Modification action) throws SQLException {
        if (db == null) {
            action.appliquer(choix);
        } else {
            db.transaction(
                    () -> {
                        db.verrouiller(choix);
                        actualiser();
                        action.appliquer(trouver(choix.id));
                    });
        }
    }

    private void matching() {
        var service = new MatchingService(users);
        var c = skill();
        var resultats = service.rechercherPartenaires(courant, c, true);
        resultats.forEach(x -> v.afficher(x.details(c)));
        v.afficher(
                service.meilleur(resultats)
                        .map(x -> "Meilleur : " + x.candidat().getNom())
                        .orElse("Aucun partenaire"));
        v.afficher(service.statistiques(resultats).toString());
    }

    private void creerDemande() throws SQLException {
        users.findAll().stream()
                .filter(Utilisateur::etudiantActif)
                .forEach(u -> v.afficher(u.getId() + " - " + u.getNom()));
        var b = user();
        v.afficher("Competence a apprendre :");
        var c = skill();
        var t = TypeEchange.valueOf(v.lire("DIRECT ou INDIRECT : ").toUpperCase(Locale.ROOT));
        if (t == TypeEchange.DIRECT) v.afficher("Competence que vous enseignerez en retour :");
        var retour = t == TypeEchange.DIRECT ? skill() : null;
        var e = exchanges.creer(courant, b, c, retour, t);
        if (db == null) demandes.add(e);
        else db.creer(e);
        v.afficher("Demande envoyee");
    }

    private void repondre() throws SQLException {
        var choix = demande();
        String reponse = v.lire("Accepter (o/n) : ");
        if (!reponse.matches("[oOnN]")) throw new IllegalArgumentException("Repondre par o ou n");
        boolean oui = reponse.equalsIgnoreCase("o");
        modifier(
                choix,
                e -> {
                    e.repondre(courant, oui);
                    if (db != null) db.statut(e);
                });
        v.afficher(trouver(choix.id).getStatut().name());
    }

    private LocalDateTime date(String texte) {
        String valeur = v.lire(texte + " (AAAA-MM-JJ ou entree pour demain) : ");
        LocalDate jour = valeur.isBlank() ? LocalDate.now().plusDays(1) : LocalDate.parse(valeur);
        return jour.atTime(LocalTime.parse(v.lire("Heure HH:mm : ")));
    }

    private void disponibilites(Utilisateur u) {
        v.afficher("Disponibilites de " + u.getNom());
        u.getDisponibilites().stream()
                .filter(d -> d.fin().isAfter(LocalDateTime.now()))
                .sorted(Comparator.comparing(Disponibilite::debut))
                .forEach(d -> v.afficher(d.debut() + " -> " + d.fin()));
    }

    private void reserver() throws SQLException {
        var choix = demande();
        if (choix.demandeur != courant || choix.getStatut() != Statut.ACCEPTE)
            throw new IllegalArgumentException(
                    "Seul le demandeur peut reserver un echange accepte");
        disponibilites(courant);
        disponibilites(choix.destinataire);
        var d = date("Debut");
        int minutes =
                entier(
                        "Minutes par seance (multiple de 30, deux seances consecutives en DIRECT) :"
                                + " ");
        modifier(
                choix,
                e -> {
                    exchanges.reserver(e, courant, d, minutes);
                    if (db != null) db.reservation(e);
                });
        v.afficher("Reservation confirmee");
    }

    private void seances() {
        var maintenant = LocalDateTime.now();
        for (var e : demandes)
            if (participe(e)) {
                int n = 0;
                for (var s : e.seances)
                    v.afficher(
                            "Echange "
                                    + e.id
                                    + " / "
                                    + (++n)
                                    + " | "
                                    + (s.fin().isAfter(maintenant) ? "A venir/en cours" : "Passee")
                                    + " | "
                                    + s
                                    + (s.aConfirme(courant) ? " | Vous avez confirme" : ""));
            }
    }

    private void confirmer() throws SQLException {
        var choix = demande();
        int n = entier("Numero seance (1 ou 2) : ");
        modifier(
                choix,
                e -> {
                    var s = e.seances.get(n - 1);

                    exchanges.confirmer(e, s, courant);
                    if (db != null) db.confirmation(e, n, courant);
                });
        v.afficher(
                trouver(choix.id).seances.get(n - 1).estTerminee()
                        ? "Seance terminee"
                        : "Attente de l'autre participant");
    }

    private void evaluer() throws SQLException {
        var e = demande();
        int n = entier("Numero seance : ");
        int note = entier("Note : ");
        String commentaire = v.lire("Commentaire : ");
        if (db == null) chat.evaluer(e.seances.get(n - 1), courant, note, commentaire);
        if (db != null) db.evaluer(e, n, courant, note, commentaire);
        v.afficher("Evaluation enregistree");
    }

    private void menu(String option) throws SQLException {
        switch (option) {
            case "0" -> deconnecter();
            case "1" -> {
                var p = courant.getPortefeuille();
                v.afficher("Solde : " + p.getSolde() + " SP, bloques : " + p.getPointsBloques());
                v.afficher(
                        "Email : "
                                + courant.getEmail()
                                + " | Role : "
                                + courant.getRole()
                                + " | Moyenne : "
                                + (courant.reputation() == 0
                                        ? "aucun avis"
                                        : courant.reputation() + "/5"));
                disponibilites(courant);
                courant.getCompetences().forEach(System.out::println);
            }
            case "2" -> matching();
            case "3" -> parcours.creer(courant, users, skills, null);
            case "4" -> parcours.consulter(courant, users, skills);
            case "5" -> creerDemande();
            case "6" -> repondre();
            case "7" -> reserver();
            case "8" -> {
                seances();
                confirmer();
            }
            case "9" -> {
                users.findAll().stream()
                        .filter(Utilisateur::etudiantActif)
                        .filter(u -> u != courant)
                        .forEach(u -> v.afficher(u.getId() + " - " + u.getNom()));
                var b = user();
                String texte = v.lire("Message : ");
                if (db == null) chat.envoyer(courant, b, texte);
                else if (client != null && client.ouvert()) {
                    try {
                        client.envoyer(b.getId(), texte);
                        v.afficher("Message enregistre");
                    } catch (java.io.IOException ex) {
                        v.afficher(
                                "Envoi incertain : consultez votre historique avant de renvoyer");
                    }
                } else {
                    new ChatDAO(db).envoyer(courant.getId(), b.getId(), texte);
                    v.afficher("Message enregistre hors ligne");
                }
            }
            case "10" -> {
                var messages =
                        db == null ? chat.lire(courant) : db.messages(users, courant.getId());
                messages.forEach(
                        m ->
                                v.afficher(
                                        m.dateEnvoi()
                                                + " vers "
                                                + m.destinataire().getNom()
                                                + " | "
                                                + m.expediteur().getNom()
                                                + " : "
                                                + m.contenu()));
            }
            case "11" -> evaluer();
            case "12" -> {
                var historique =
                        db == null
                                ? exchanges.transactions().stream()
                                        .filter(
                                                t ->
                                                        t.source().equals(courant.getNom())
                                                                || t.destination()
                                                                        .equals(courant.getNom()))
                                        .toList()
                                : db.transactions(courant.getId());
                historique.forEach(System.out::println);
            }
            case "13" -> {
                var c =
                        new UtilisateurCompetence(
                                skill(),
                                Niveau.valueOf(v.lire("Niveau : ").toUpperCase(Locale.ROOT)),
                                TypeCompetence.valueOf(
                                        v.lire("MAITRISEE ou RECHERCHEE : ")
                                                .toUpperCase(Locale.ROOT)));
                if (courant.getCompetences().stream()
                        .anyMatch(
                                x -> x.competence().equals(c.competence()) && x.type() == c.type()))
                    throw new IllegalArgumentException("Enregistrement deja existant");
                if (db == null) courant.ajouterCompetence(c);
                else db.ajouterCompetence(courant, c);
            }
            case "14" -> {
                disponibilites(courant);
                var d = date("Nouveau creneau");
                var fin = d.with(LocalTime.parse(v.lire("Fin HH:mm (meme jour) : ")));
                if (!d.isAfter(LocalDateTime.now()))
                    throw new IllegalArgumentException("Date future requise");
                var plage = new Disponibilite(d, fin);
                if (db != null) db.disponibilite(courant.getId(), plage);
                else courant.ajouterDisponibilite(plage);
                v.afficher("Disponibilite enregistree");
            }
            case "15" -> seances();
            case "16" -> {
                seances();
                var choix = demande();
                if (v.lire("Annuler la reservation entiere (o/n) ? ").equalsIgnoreCase("o")) {
                    modifier(
                            choix,
                            e -> {
                                exchanges.annuler(e, courant);
                                if (db != null) db.annulation(e);
                            });
                    v.afficher("Reservation annulee");
                }
            }
            case "18" -> afficherDemandes();
            case "17" -> {
                String nom = AuthService.nomValide(v.lire("Nouveau nom : "));
                if (db != null) db.renommer(courant.getId(), nom);
                courant.modifierProfil(nom);
            }
            default -> v.afficher("Choix invalide");
        }
    }

    private network.Client client;

    private void deconnecter() {
        if (client != null) client.close();
        client = null;
        courant = null;
    }

    private void connexionChat(String secret) {
        if (db == null || !courant.etudiantActif() || "off".equals(System.getenv("SKILLSWAP_CHAT")))
            return;
        try {
            String ticket = new ChatDAO(db).ticket(courant.getId(), secret);
            client =
                    new network.Client(
                            network.Server.portConfigure(),
                            ticket,
                            texte -> v.afficher("\n[Prive] Etudiant " + texte));
            v.afficher("Messagerie en direct connectee");
        } catch (java.io.IOException | SQLException | IllegalArgumentException ex) {
            v.afficher(
                    "Chat indisponible ("
                            + ex.getClass().getSimpleName()
                            + "). Mode historique JDBC. Reconnectez-vous apres lancement du"
                            + " serveur.");
        }
    }

    public void run() {
        try {
            boucle();
        } finally {
            deconnecter();
        }
    }

    private void boucle() {
        v.afficher("=== SkillSwap === " + (db == null ? "[Memoire]" : "[MySQL]"));
        if (db == null)
            v.afficher("Comptes demo : sara@test.ma / omar@test.ma ; mot de passe demo123");
        while (true) {
            try {
                if (courant == null) {
                    String email = v.lire("Email (I pour inscription, 0 pour quitter) : ");
                    if (email.equals("0")) return;
                    if (db != null) db.transaction(this::actualiser);
                    if (email.equalsIgnoreCase("I")) {
                        new AuthService(users)
                                .inscrire(
                                        v.lire("Nom : "),
                                        v.lire("Email : "),
                                        v.secret("Mot de passe (8 caracteres minimum) : "),
                                        db);
                        v.afficher("Inscription reussie");
                        continue;
                    }
                    String secret = v.secret("Mot de passe : ");
                    courant = new AuthService(users).login(email, secret).orElse(null);
                    if (courant != null) connexionChat(secret);
                    if (courant == null) v.afficher("Identifiants invalides");
                    continue;
                }
                if (courant.getRole() == Role.ADMIN) {
                    db.transaction(this::actualiser);
                    if (!new AdminController(v, new AdminService(db, courant))
                            .action(users, skills, demandes)) deconnecter();
                    continue;
                }
                v.afficher(
                        """
                        ==============================================
                         SkillSwap | %s | %d SP disponibles
                        ==============================================
                         1  Profil et solde           2  Matching
                         3  Parcours IA / local       4  Mes parcours
                         5  Demander un echange       6  Repondre
                         7  Reserver                  8  Confirmer
                         9  Envoyer un message       10  Historique du chat
                        11  Evaluer une seance       12  Transactions
                        13  Ajouter une competence   14  Ajouter une disponibilite
                        15  Mes seances              16  Annuler une reservation
                        17  Modifier mon nom         18  Mes demandes
                         0  Deconnexion
                        """
                                .formatted(courant.getNom(), courant.getPortefeuille().getSolde()));
                String choix = v.lire("Choix : ");
                if (db != null && !choix.equals("0")) db.transaction(this::actualiser);
                menu(choix);
            } catch (ConsoleView.FinSaisie fin) {
                return;
            } catch (SQLException ex) {
                if (ex.getErrorCode() == 1062) v.afficher("Erreur : enregistrement deja existant");
                else {
                    v.afficher(
                            "Erreur MySQL (etat "
                                    + ex.getSQLState()
                                    + ", code "
                                    + ex.getErrorCode()
                                    + ")");
                    if (ex.getSQLState() != null && ex.getSQLState().startsWith("08")) return;
                }
            } catch (NoSuchElementException | IndexOutOfBoundsException ex) {
                v.afficher("Erreur : identifiant ou numero introuvable");
            } catch (NumberFormatException | java.time.DateTimeException ex) {
                v.afficher("Erreur : verifier le nombre, la date ou l'heure");
            } catch (RuntimeException ex) {
                v.afficher(
                        "Erreur : "
                                + (ex.getMessage() == null ? "Saisie invalide" : ex.getMessage()));
            }
        }
    }
}
