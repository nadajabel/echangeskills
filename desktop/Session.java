package desktop;

import dao.*;
import enums.*;
import model.*;
import service.*;

import java.io.IOException;
import java.sql.*;
import java.util.*;

// Each desktop window has an independent identity and chat connection.
final class Session implements AutoCloseable {
    static final boolean DEMO = "yes".equals(System.getenv("SKILLSWAP_TEMPORARY"))
            && System.getenv().getOrDefault("DB_URL","").matches("jdbc:mysql://127\\.0\\.0\\.1:(?!3306/)\\d+/skillswap");
    private long userId;
    private volatile network.Client client;
    private volatile boolean closed;
    private final Runnable onMessage;
    Snapshot data;

    Session(Runnable onMessage) { this.onMessage = onMessage; }

    static final class Snapshot {
        final UtilisateurDAO people = new UtilisateurDAO();
        final CompetenceDAO skills = new CompetenceDAO();
        final List<Echange> exchanges = new ArrayList<>();
        final Set<String> reviews = new HashSet<>();
        List<Message> messages = List.of();
        List<Transaction> transfers = List.of();
        List<ParcoursDAO.Fiche> plans = List.of();
        final Map<AdminDAO.Liste,List<String>> reports = new EnumMap<>(AdminDAO.Liste.class);
        String stats;
        Utilisateur me;

        Snapshot(JdbcDAO db,long id) throws SQLException {
            db.charger(people,skills,exchanges);
            if (id != 0) me = people.findById(id).filter(Utilisateur::actif)
                    .orElseThrow(() -> new SecurityException("Ce compte est désactivé."));
        }
        List<Echange> mine() {
            return exchanges.stream().filter(e -> me == e.demandeur || me == e.destinataire).toList().reversed();
        }
        List<Utilisateur> partners() {
            return people.findAll().stream().filter(u -> u != me && u.etudiantActif()).toList();
        }
        List<MatchResult> matches(Competence skill) {
            return new MatchingService(people).rechercherPartenaires(me,skill,false);
        }
        AdminService admin(JdbcDAO db) { return new AdminService(db,me); }
    }

    void load() throws Exception {
        try (var c = Connexion.ouvrir()) {
            var db = new JdbcDAO(c);
            db.transaction(() -> {
                var s = new Snapshot(db,userId);
                if (s.me.getRole() == Role.ADMIN) {
                    var admin = s.admin(db);
                    s.stats = admin.statistiques(s.people.findAll(),s.skills.findAll(),s.exchanges);
                    for (var t : List.of(AdminDAO.Liste.ECHANGES,AdminDAO.Liste.SEANCES,
                            AdminDAO.Liste.TRANSACTIONS,AdminDAO.Liste.AVIS)) s.reports.put(t,admin.liste(t,""));
                } else {
                    s.plans = new ParcoursDAO(db).lister(userId);
                    s.transfers = db.transactions(userId).reversed();
                    s.messages = db.messages(s.people,userId);
                    try (var p = c.prepareStatement("SELECT s.echange_id,s.numero FROM evaluations a JOIN seances s ON s.id=a.seance_id WHERE a.auteur_id=?")) {
                        p.setLong(1,userId);
                        try(var r=p.executeQuery()) {
                            while(r.next()) s.reviews.add(r.getLong(1)+"/"+r.getInt(2));
                        }
                    }
                }
                data = s;
            });
        }
    }

    void authenticate(String name,String email,String password) throws Exception {
        try (var c=Connexion.ouvrir()) {
            var db = new JdbcDAO(c);
            var s = new Snapshot(db,0);
            var auth = new AuthService(s.people);
            if (name != null) {
                auth.inscrire(name,email,password,db);
                auth = new AuthService(new Snapshot(db,0).people);
            }
            var u = auth.login(email,password).orElseThrow(() ->
                    new IllegalArgumentException("Adresse ou mot de passe incorrect, ou compte désactivé."));
            userId = u.getId();
            if (u.etudiantActif() && !"off".equals(System.getenv("SKILLSWAP_CHAT"))) {
                try {
                    var ticket = new ChatDAO(db).ticket(userId,password);
                    client = new network.Client(network.Server.portConfigure(),ticket,msg -> onMessage.run());
                    if (closed) client.close();
                } catch (SQLException | IOException | IllegalArgumentException unavailable) {
                    // JDBC still supports sending and reading messages without a chat server.
                    client = null;
                }
            }
        }
    }
    boolean live() { return client != null && client.ouvert(); }
    public void close() {
        closed = true;
        if (client != null) client.close();
    }

    @FunctionalInterface interface Change { void run(JdbcDAO db,Snapshot s) throws SQLException; }
    @FunctionalInterface interface ExchangeChange {
        void run(JdbcDAO db, EchangeService service,Echange e,Utilisateur me) throws SQLException;
    }

    void change(Change action) throws Exception {
        try (var c=Connexion.ouvrir()) {
            var db = new JdbcDAO(c);
            db.transaction(() -> action.run(db,new Snapshot(db,userId)));
        }
    }

    void update(Echange previous,ExchangeChange action) throws Exception {
        try (var c=Connexion.ouvrir()) {
            var db = new JdbcDAO(c);
            db.transaction(() -> {
                db.verrouiller(previous);
                var s = new Snapshot(db,userId);
                var e = s.mine().stream().filter(x -> x.id.equals(previous.id)).findFirst().orElseThrow();
                action.run(db,new EchangeService(s.exchanges),e,s.me);
            });
        }
    }

    void request(Utilisateur peer,Competence skill,Competence back) throws Exception {
        change((db,s) -> {
            var other = s.people.findById(peer.getId()).orElseThrow();
            var want = s.skills.findById(skill.id()).orElseThrow();
            var give = back == null ? null : s.skills.findById(back.id()).orElseThrow();
            db.creer(new EchangeService(s.exchanges).creer(s.me,other,want,give,
                    give == null ? TypeEchange.INDIRECT : TypeEchange.DIRECT));
        });
    }

    void plan(Objectif goal,boolean online) throws Exception {
        var generated = new AgentIA().generer(goal,data.me.getCompetences(),
                online && !DEMO ? OpenAIClient.environnement() : null);
        try (var c=Connexion.ouvrir()) {
            var db = new JdbcDAO(c);
            new Snapshot(db,userId);
            new ParcoursDAO(db).enregistrer(userId,generated);
        }
    }

    void send(long target,String text) throws Exception {
        if (live()) {
            try { client.envoyer(target,text); }
            catch (IOException e) { throw new IllegalArgumentException("Envoi incertain. Actualisez la conversation avant de réessayer."); }
        } else try (var c=Connexion.ouvrir()) {
            new ChatDAO(new JdbcDAO(c)).envoyer(userId,target,text);
        }
    }
}
