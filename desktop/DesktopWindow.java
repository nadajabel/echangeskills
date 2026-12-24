package desktop;

import dao.*;
import enums.*;
import model.*;
import service.*;

import javafx.animation.*;
import javafx.application.Platform;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import javafx.stage.*;
import javafx.util.Duration;

import java.nio.file.Path;
import java.sql.SQLException;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.function.*;
import static desktop.Ui.*;

final class DesktopWindow {
    enum Page {
        HOME("Accueil","home"), SEARCH("Partenaires","search"), PLANS("Mes parcours","book"),
        DEALS("Échanges","swap"), LESSONS("Séances","calendar"), CHAT("Messages","chat"),
        WALLET("Portefeuille","wallet"), PROFILE("Mon profil","profile"),
        ADMIN("Vue générale","home"), USERS("Utilisateurs","profile"), CATALOG("Catalogue","book"),
        REPORTS("Activité","calendar");
        final String label,icon;
        Page(String label,String icon){this.label=label;this.icon=icon;}
    }
    static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("EEE d MMM  ·  HH:mm",Locale.FRENCH);
    static final DateTimeFormatter DAY=DateTimeFormatter.ofPattern("EEEE d MMMM",Locale.FRENCH);
    final Stage stage;
    final StackPane root=new StackPane();
    private final BorderPane shell=new BorderPane();
    private final StackPane overlay=css(new StackPane(),"overlay");
    private final Label toast=text("","toast");
    private final PauseTransition fade=new PauseTransition(Duration.seconds(3));
    private final Timeline poll=new Timeline(new KeyFrame(Duration.seconds(5),e -> {
        if (pageIsChat() && !this.session.live()) receive();
    }));
    private final ProgressIndicator spinner=new ProgressIndicator();
    private Session session;
    Session.Snapshot s;
    private Utilisateur me;
    Page page;
    boolean busy;
    private boolean pending;
    private long skillId,peerId,planId;
    private boolean remaining;
    private String draft="";
    private TextField composer;
    private double scrollPosition;
    private ScrollPane body;
    private VBox list;
    private boolean modal;
    private boolean disposed;

    DesktopWindow(Stage stage) {
        this.stage=stage;
        var bounds=Screen.getPrimary().getVisualBounds();
        var scene=new Scene(root,Math.min(1210,bounds.getWidth()*.94),Math.min(805,bounds.getHeight()*.88));
        scene.getStylesheets().add(Path.of("desktop","style.css").toUri().toString());
        stage.setScene(scene);
        stage.setMinWidth(Math.min(935,bounds.getWidth()));
        stage.setMinHeight(Math.min(625,bounds.getHeight()-40));
        stage.setOnHidden(e -> {disposed=true; poll.stop(); if(session!=null)session.close();});
        root.getChildren().addAll(shell,overlay,spinner,toast);
        spinner.setMaxSize(44,44);
        spinner.setVisible(false);
        toast.setVisible(false);
        toast.setMouseTransparent(true);
        toast.setMaxWidth(Region.USE_PREF_SIZE);
        root.heightProperty().addListener((o,a,h) -> root.pseudoClassStateChanged(
                javafx.css.PseudoClass.getPseudoClass("compact"),h.doubleValue()<725));
        root.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("compact"),scene.getHeight()<725);
        StackPane.setAlignment(toast,Pos.BOTTOM_CENTER);
        StackPane.setMargin(toast,new Insets(20));
        fade.setOnFinished(e -> toast.setVisible(false));
        scene.setOnKeyPressed(e -> {
            if(busy)return;
            if(e.getCode()==KeyCode.ESCAPE && modal) dismiss();
            if(e.getCode()==KeyCode.F5 && !modal && me!=null) go(page);
        });
        poll.setCycleCount(Animation.INDEFINITE);
        poll.play();
        login(false);
    }

    void show(){stage.show();}
    private void notifyUser(String message,boolean error) {
        toast.setText(message);
        toast.setStyle("-fx-background-color:"+(error?"#983b35":"#194e41")+";");
        toast.setVisible(true); fade.playFromStart();
    }
    private String problem(Exception ex) {
        if (ex instanceof NumberFormatException || ex instanceof DateTimeException)
            return "Vérifiez la date, les heures (HH:mm) et les valeurs numériques.";
        if(ex instanceof SQLException sql) {
            if(sql.getErrorCode()==1062)return "Ce compte, cet avis ou cette entrée existe déjà.";
            if(sql.getSQLState()!=null && !sql.getSQLState().startsWith("08"))
                return "La base a refusé la modification. Actualisez la page et vérifiez vos données.";
        }
        if(ex instanceof SQLException || ex instanceof java.io.IOException)
            return "Connexion MySQL impossible. Démarrez Docker Desktop et la base SkillSwap, puis réessayez.";
        if(ex instanceof NoSuchElementException)return "Cette donnée a changé. Actualisez la page.";
        return ex.getMessage()==null?"Vérifiez les champs du formulaire.":ex.getMessage();
    }
    @FunctionalInterface interface Job {void run() throws Exception;}
    private void run(Job job,Page next,String success) {
        if (busy || disposed) return;
        if (pageIsChat() && composer!=null) draft=composer.getText();
        var current=session;
        var position=body!=null && next==page ? body.getVvalue():0;
        busy=true;
        shell.setDisable(true); overlay.setDisable(true); spinner.setVisible(true); toast.setVisible(false);
        Thread.startVirtualThread(() -> {
            Exception fault=null;
            boolean written=false;
            try { job.run(); written=true; current.load(); }
            catch(Exception ex) { fault=ex; }
            final Exception failure=fault;
            final boolean committed=written && success!=null;
            Platform.runLater(() -> {
                if (disposed) {current.close();return;}
                busy=false; shell.setDisable(modal); overlay.setDisable(false); spinner.setVisible(false);
                if (failure!=null) {
                    if (failure instanceof SecurityException || me==null) {
                        current.close();
                        if(me!=null) login(false);
                    }
                    if (committed) dismiss();
                    notifyUser((committed?"Action effectuée. Actualisation impossible. ":"")+problem(failure),true);
                } else {
                    dismiss();
                    if(next!=Page.CHAT || success!=null) draft="";
                    s=current.data; me=s.me;
                    page=me.getRole()==Role.ADMIN && next==Page.HOME ? Page.ADMIN : next;
                    scrollPosition=position;
                    render();
                    if(success!=null)notifyUser(success,false);
                }
                if(pending){pending=false; receive();}
            });
        });
    }
    private boolean pageIsChat(){return page==Page.CHAT && me!=null;}
    private void receive() {
        if(disposed)return;
        if(busy) {pending=true;return;}
        if(me==null)return;
        if (!pageIsChat() || modal) {notifyUser("Nouveau message reçu. Consultez Messages.",false);return;}
        var current=session;
        Thread.startVirtualThread(() -> {
            try {
                final Session.Snapshot fresh;
                try(var c=Connexion.ouvrir()){
                    var db=new JdbcDAO(c);
                    var snap=new Session.Snapshot(db,current.data.me.getId());
                    snap.messages=db.messages(snap.people,snap.me.getId());
                    fresh=snap;
                }
                Platform.runLater(() -> {
                    if(current!=session || !pageIsChat() || disposed || modal)return;
                    if(busy){pending=true;return;}
                    if(fresh.messages.size()!=s.messages.size()) {
                        boolean focus=composer!=null && composer.isFocused();
                        if(composer!=null)draft=composer.getText();
                        s.messages=fresh.messages;
                        s.people.findAll().forEach(u->fresh.people.findById(u.getId()).ifPresent(x->u.activer(x.actif())));
                        for(var u:fresh.people.findAll())if(s.people.findById(u.getId()).isEmpty())s.people.save(u.getId(),u);
                        render();
                        if(focus && composer!=null){composer.requestFocus();composer.end();}
                    }
                });
            } catch(Exception ex){
                Platform.runLater(() -> {
                    if (session!=current || disposed) return;
                    if (ex instanceof SecurityException && !busy) login(false);
                    notifyUser(problem(ex),true);
                });
            }
        });
    }

    void go(Page next){ run(() -> {},next,null); }
    private void dismiss(){
        modal=false; overlay.getChildren().clear(); overlay.setVisible(false); shell.setDisable(false);
    }
    private void dialog(String heading,String submit,Supplier<Job> prepare,Page next,String success,Node... fields){
        var confirm=primary(submit,() -> {
            try {run(prepare.get(),next,success);}
            catch(Exception ex){notifyUser(problem(ex),true);}
        });
        var box=card(row(10,grow(title(heading)),link("Fermer",this::dismiss)));
        box.getChildren().addAll(fields);
        box.getChildren().add(row(10,gap(),soft("Retour",this::dismiss),confirm));
        box.setMaxWidth(500);
        var pane=scroll(box);
        pane.setMaxWidth(510);
        pane.setMaxHeight(Region.USE_PREF_SIZE);
        pane.prefHeightProperty().bind(javafx.beans.binding.Bindings.min(root.heightProperty().subtract(50),javafx.beans.binding.Bindings.createDoubleBinding(()->box.prefHeight(488)+6,box.layoutBoundsProperty())));
        pane.getStyleClass().add("dialog");
        overlay.getChildren().setAll(pane);
        overlay.setVisible(true);
        shell.setDisable(true);
        modal=true;
        Platform.runLater(() -> {if(modal)confirm.requestFocus();});
    }
    void login(boolean register){
        if(session!=null)session.close();
        me=null; s=null; page=null; body=null; peerId=planId=skillId=0; draft=""; composer=null; remaining=false;
        stage.setTitle("SkillSwap"+(Session.DEMO?"  •  Démonstration":""));
        dismiss(); shell.setLeft(null); shell.setTop(null);
        var name=input("Prénom et nom");
        var email=input("vous@exemple.fr");
        var password=new PasswordField();
        password.setPromptText(register?"8 caractères minimum":"Votre mot de passe");
        var enter=primary(register?"Créer mon compte":"Se connecter",() ->
                signIn(register?name.getText():null,email.getText(),password.getText()));
        enter.setMaxWidth(Double.MAX_VALUE);
        password.setOnAction(e -> enter.fire());
        email.setOnAction(e -> password.requestFocus());
        var form=col(15,brand(),text(register?"Créer un compte":"Bon retour !","heading"),
                note(register?"Rejoignez la communauté avec 40 SkillPoints.":"Connectez-vous à votre espace d’apprentissage."));
        if(register)form.getChildren().add(field("Nom",name));
        form.getChildren().addAll(field("Adresse e-mail",email),field("Mot de passe",password),enter,
            link(register?"J’ai déjà un compte":"Pas encore de compte ?  S’inscrire",() -> login(!register)));
        if(Session.DEMO && !register){
            var choices=row(10);
            for(String a:List.of("Sara","Omar","Coach")) choices.getChildren().add(grow(soft(a,() ->
                    signIn(null,a.toLowerCase(Locale.ROOT)+"@test.ma","demo123"))));
            form.getChildren().addAll(new Separator(),text("Accès démo en un clic","caption"),choices,
                    note("Base temporaire  ·  Coach ouvre l’administration."));
        }
        form.setMaxWidth(388); form.setMaxHeight(Region.USE_PREF_SIZE);
        form.setPadding(new Insets(20));
        var art=css(col(22,illustration(),text("Partager un savoir.\nEn apprendre un autre.","welcome"),
                text("Trouvez un partenaire, échangez vos compétences et progressez ensemble.","light")),"intro");
        art.setAlignment(Pos.CENTER_LEFT);
        art.setMaxHeight(Double.MAX_VALUE);
        var left=new StackPane(art);
        left.getStyleClass().add("intro");
        left.prefWidthProperty().bind(shell.widthProperty().multiply(.46));
        var area=new StackPane(form);
        area.minHeightProperty().bind(shell.heightProperty().subtract(4));
        var right=scroll(area); right.setFitToWidth(true);
        shell.setCenter(row(0,left,grow(right)));
    }
    void signIn(String name,String email,String password){
        session=new Session(() -> Platform.runLater(this::receive));
        run(() -> session.authenticate(name,email,password),Page.HOME,null);
    }
    private void render(){
        boolean admin=me.getRole()==Role.ADMIN;
        stage.setTitle("SkillSwap  •  "+me.getNom()+"  —  "+page.label+(Session.DEMO?"  (démo)":""));
        var nav=css(col(5,brand(),text(admin?"ADMINISTRATION":"MON ESPACE","eyebrow")),"sidebar");
        nav.setMinHeight(0); nav.setPrefWidth(221); nav.setMinWidth(205);
        var pages=admin?List.of(Page.ADMIN,Page.USERS,Page.CATALOG,Page.REPORTS):
                List.of(Page.HOME,Page.SEARCH,Page.PLANS,Page.DEALS,Page.LESSONS,Page.CHAT,Page.WALLET,Page.PROFILE);
        for(var item:pages){
            var b=btn(item.label,item==page?"nav active":"nav",()->go(item));
            b.setGraphic(icon(item.icon,item==page?"#105943":"#546963"));
            b.setMaxWidth(Double.MAX_VALUE);
            b.setAlignment(Pos.CENTER_LEFT);
            nav.getChildren().add(b);
        }
        nav.getChildren().add(verticalGap());
        var add=soft("Autre fenêtre",()-> new DesktopWindow(new Stage()).show());
        add.setGraphic(icon("plus","#1d5b4c"));add.setMaxWidth(Double.MAX_VALUE);
        nav.getChildren().add(add);
        var leave=btn("Déconnexion","nav",()->login(false));
        leave.setGraphic(icon("exit","#53655e"));
        nav.getChildren().addAll(new Separator(),row(10,avatar(me.getNom()),grow(col(2,text(me.getNom(),"caption"),
                note(admin?"Administration":"Étudiant")))),leave);
        shell.setLeft(nav);
        var reload=soft("",()->go(page));
        reload.setGraphic(icon("refresh","#225649"));
        reload.setTooltip(new Tooltip("Actualiser (F5)"));
        reload.setAccessibleText("Actualiser");
        var top=row(13,grow(text(page==Page.HOME?"Bonjour, "+me.getNom()+" !":page.label,"heading")));
        if(Session.DEMO)top.getChildren().add(css(text("Démo","chip"),"amber"));
        if(!admin)top.getChildren().add(soft(me.getPortefeuille().getSolde()+" SP",()->go(Page.WALLET)));
        top.getChildren().add(reload);
        top.setPadding(new Insets(24, gutter(),16,gutter()));
        list=col(18);
        list.setPadding(new Insets(4,gutter(),32,gutter()));
        body=scroll(list);
        var content=new BorderPane(body);
        content.setTop(top);
        shell.setCenter(content);
        switch(page){
            case HOME -> home();
            case SEARCH -> search();
            case PLANS -> plans();
            case DEALS -> deals();
            case LESSONS -> lessons();
            case WALLET -> wallet();
            case PROFILE -> profile();
            case CHAT -> chat(content);
            default -> admin();
        }
        body.setVvalue(scrollPosition);
    }
    private int gutter(){return root.getWidth()<1060?20:32;}
    private void add(Node... nodes){list.getChildren().addAll(nodes);}
    private void empty(String heading,String detail,Node button){add(card(title(heading),note(detail),button));}
    private VBox metric(String symbol,String value,String label,String tone){
        var square=css(new StackPane(icon(symbol,"#1a5146")),"tile "+tone);
        square.setMinSize(42,42);square.setMaxSize(42,42);
        var box=css(col(0,row(12,square,grow(col(2,text(value,"number"),note(label))))),"metric");
        box.setPrefWidth(1); box.setMinWidth(0);
        return grow(box);
    }
    private String label(Object o){
        return switch(o.toString()){
            case "MAITRISEE" -> "Je maîtrise"; case "RECHERCHEE" -> "Je recherche";
            case "DEBUTANT" -> "Débutant"; case "INTERMEDIAIRE" -> "Intermédiaire";case "AVANCE" -> "Avancé";
            case "EN_ATTENTE" -> "En attente"; case "ACCEPTE" -> "Accepté"; case "REFUSE" -> "Refusé";
            case "TERMINE","TERMINEE" -> "Terminé"; case "ANNULE" -> "Annulé";
            case "DIRECT" -> "Direct"; case "INDIRECT" -> "Avec points"; case "A_FAIRE" -> "À faire";
            case "EN_COURS" -> "En cours"; case "TRANSFERT" -> "Transfert"; case "BLOCAGE" -> "Blocage";
            case "REMBOURSEMENT" -> "Remboursement"; default -> o.toString();
        };
    }
    private String slots(Utilisateur u){
        var dates=MatchingService.futures(u).stream().map(d -> DATE.format(d.debut())+" – "+d.fin().toLocalTime()).toList();
        return dates.isEmpty()?"Aucun créneau annoncé":String.join("     /     ",dates);
    }
    private Competence selectedSkill(){
        return s.skills.findById(skillId).orElseGet(() -> s.skills.findAll().stream().filter(me::recherche)
                .findFirst().orElse(s.skills.findAll().isEmpty()?null:s.skills.findAll().getFirst()));
    }
    private void openChat(Utilisateur u){peerId=u.getId();draft="";go(Page.CHAT);}
    private void home(){
        var skill=selectedSkill();
        var plan=s.plans.isEmpty()?null:s.plans.getFirst();
        var welcome=col(9,text(plan==null?"VOTRE PROCHAIN OBJECTIF":"REPRENDRE MON PARCOURS","overline"),
                text(plan==null?(skill==null?"Que voulez-vous apprendre ?":"Apprendre "+skill.nom()):plan.parcours().titre(),"heroTitle"),
                text(plan==null?"Créez un programme adapté à votre niveau et à votre rythme.":
                    Math.round(plan.parcours().calculerProgression())+" % du parcours terminé","light"),
                btn(plan==null?"Créer un parcours  →":"Continuer  →","lime",() -> {
                    if(plan==null)planDialog(null); else {planId=plan.id();remaining=false;go(Page.PLANS);}
                }));
        var art=illustration();art.setMouseTransparent(true);
        var hero=css(row(12,grow(welcome),art),"hero");
        var mine=s.mine();
        var lessons=mine.stream().flatMap(e->e.seances.stream()).filter(x->!x.estAnnulee()).sorted(Comparator.comparing(x->x.date)).toList();
        var upcoming=lessons.stream().filter(x->x.fin().isAfter(LocalDateTime.now())).toList();
        var todo=lessons.stream().filter(x -> !x.estTerminee() && !x.aConfirme(me) && !x.fin().isAfter(LocalDateTime.now())).toList();
        add(hero,row(14,metric("calendar",""+upcoming.size(),"Séances à venir","mint"),
                metric("swap",""+mine.stream().filter(e->e.getStatut()==Statut.EN_ATTENTE).count(),"Demandes en attente","peach"),
                metric("book",""+s.plans.size(),"Parcours créés","lilac")));
        var agenda=card(row(6,grow(title("Mes séances")),link("Tout voir",()->go(Page.LESSONS))));
        var next=!todo.isEmpty()?todo.getFirst():!upcoming.isEmpty()?upcoming.getFirst():null;
        if(next==null)agenda.getChildren().addAll(note("Aucune séance à confirmer ou à venir."),soft("Mes échanges",()->go(Page.DEALS)));
        else {
            var peer=next.enseignant==me?next.apprenant:next.enseignant;
            agenda.getChildren().addAll(row(12,avatar(peer.getNom()),grow(col(3,text(next.competence.nom()+" avec "+peer.getNom(),"caption"),
                    note(DATE.format(next.date)+"  ·  "+next.duree+" min")))),
                    soft(todo.isEmpty()?"Voir la séance":"Séance à confirmer  →",()->go(Page.LESSONS)));
        }
        var match=card(title("Partenaire suggéré"));
        var result=skill==null?List.<MatchResult>of():s.matches(skill);
        if(result.isEmpty())match.getChildren().addAll(note("Explorez les compétences de la communauté."),soft("Rechercher",()->go(Page.SEARCH)));
        else{
            var best=result.getFirst();
            var u=best.candidat();
            match.getChildren().addAll(row(10,avatar(u.getNom()),grow(col(3,text(u.getNom(),"caption"),note(skill.nom()+"  ·  "+label(best.type())))),chip(best.score()+" %")),
                    row(8,primary("Proposer",()->request(u,skill)),soft("Message",()->openChat(u))));
        }
        agenda.setPrefWidth(1);match.setPrefWidth(1);
        add(row(16,grow(agenda),grow(match)));
    }

    private void search(){
        if(s.skills.findAll().isEmpty()){add(note("Le catalogue est vide."));return;}
        var skill=selectedSkill();
        var chooser=select(s.skills.findAll(),Competence::nom);
        chooser.setValue(skill);
        chooser.setOnAction(e->{skillId=chooser.getValue().id();scrollPosition=0;render();});
        var results=s.matches(skill);
        add(card(row(20,grow(field("Je souhaite apprendre",chooser)),chip(results.size()+" partenaire(s)"))));
        for(var r:results){
            var u=r.candidat();
            var level=u.getCompetences().stream().filter(c->c.competence().equals(skill) && c.type()==TypeCompetence.MAITRISEE)
                    .findFirst().orElseThrow().niveau();
            var rating=u.reputation()==0?"Aucun avis":String.format(Locale.FRENCH,"★ %.1f / 5",u.reputation());
            add(card(row(12,avatar(u.getNom()),grow(col(3,title(u.getNom()),note(skill.nom()+"  ·  "+label(level)+"  ·  "+rating))),
                    chip(label(r.type())),chip(r.score()+" % compatible")),
                    note(slots(u)),row(10,primary("Proposer un échange",()->request(u,skill)),soft("Envoyer un message",()->openChat(u)))));
        }
        if(results.isEmpty())empty("Aucun partenaire pour "+skill.nom(),"Essayez une autre compétence ou indiquez vos centres d’intérêt.",
                soft("Modifier mon profil",()->go(Page.PROFILE)));
    }
    private void request(Utilisateur u,Competence skill){
        var returns=s.skills.findAll().stream().filter(c->!c.equals(skill)&&me.maitrise(c)&&u.recherche(c)).toList();
        var options=new ArrayList<String>();
        for(var c:returns)options.add("Direct  ·  Je propose "+c.nom());
        options.add("Avec points  ·  10 SP par 30 min");
        var choice=select(options,x->x);
        dialog("Échange avec "+u.getNom(),"Envoyer la demande",()->{
            int i=choice.getSelectionModel().getSelectedIndex();
            var back=i<returns.size()?returns.get(i):null;
            return ()->session.request(u,skill,back);
        },Page.DEALS,"Demande envoyée",text("Apprendre "+skill.nom(),"caption"),field("Formule",choice),
            note("L’échange direct comprend deux séances gratuites. Avec les points, le montant est bloqué à la réservation."));
    }
    private void deals(){
        add(row(10,grow(note("Demandes envoyées et reçues")),primary("Nouvel échange",()->go(Page.SEARCH))));
        if(s.mine().isEmpty())add(card(title("Aucune demande"),note("Choisissez une compétence et proposez un échange à un partenaire.")));
        for(var e:s.mine()){
            boolean sender=e.demandeur==me;
            var u=sender?e.destinataire:e.demandeur;
            var actions=row(10);
            if(e.getStatut()==Statut.EN_ATTENTE && !sender){
                for(var ok:List.of(true,false)) actions.getChildren().add(btn(ok?"Accepter":"Refuser",ok?"primary":"soft",()->
                    run(()->session.update(e,(db,service,fresh,actor)->{
                        fresh.repondre(actor,ok);db.statut(fresh);
                    }),page,ok?"Demande acceptée":"Demande refusée")));
            }
            if(!e.seances.isEmpty())actions.getChildren().add(soft("Voir les séances",()->go(Page.LESSONS)));
            else if(e.getStatut()==Statut.ACCEPTE && sender)actions.getChildren().add(primary("Réserver",()->booking(e)));
            else if(e.getStatut()==Statut.ACCEPTE)actions.getChildren().add(note("En attente de réservation"));
            actions.getChildren().add(link("Message",()->openChat(u)));
            add(card(row(12,avatar(u.getNom()),grow(col(4,title(e.competence.nom()+(e.retour==null?"":"   ↔   "+e.retour.nom())),
                    note("#"+e.id+"   ·   "+(sender?"Envoyée à ":"Reçue de ")+u.getNom()+"   ·   "+label(e.type)))),
                    chip(label(e.getStatut()))),actions));
        }
    }
    private DatePicker day(){
        var d=new DatePicker(LocalDate.now().plusDays(1));d.setEditable(false);return d;
    }
    private void booking(Echange e){
        var date=day();var start=input("HH:mm");start.setText("09:00");
        var duration=select(java.util.stream.IntStream.rangeClosed(1,48).map(x->x*30).boxed().toList(),x->x+" min");
        duration.setValue(60);
        var cost=note("");
        Runnable calculate=()->cost.setText(e.type==TypeEchange.DIRECT?"Deux séances consécutives de "+duration.getValue()+" min  ·  0 SP":
                "Montant à bloquer  ·  "+duration.getValue()/30*10+" SP");
        duration.setOnAction(x->calculate.run());calculate.run();
        dialog("Réserver · "+e.competence.nom(),"Réserver",()->{
            var when=Objects.requireNonNull(date.getValue(),"Choisissez une date").atTime(LocalTime.parse(start.getText().strip()));
            int minutes=duration.getValue();
            return ()->session.update(e,(db,service,fresh,actor)->{
                service.reserver(fresh,actor,when,minutes);db.reservation(fresh);
            });
        },Page.LESSONS,"Réservation confirmée",note("Vous   ·   "+slots(me)),note(e.destinataire.getNom()+"   ·   "+slots(e.destinataire)),
                field("Date",date),row(12,grow(field("Début",start)),grow(field("Durée par séance",duration))),cost);
    }
    private void lessons(){
        add(row(12,grow(note("Après chaque séance, les deux participants confirment leur présence.")),
                soft("Mes échanges",()->go(Page.DEALS))));
        boolean found=false;
        for(var e:s.mine())for(var lesson:e.seances){
            found=true;
            var u=lesson.enseignant==me?lesson.apprenant:lesson.enseignant;
            int n=e.seances.indexOf(lesson)+1;
            var actions=row(10);
            var now=LocalDateTime.now();
            String status=lesson.estAnnulee()?"Annulée":lesson.estTerminee()?"Terminée":
                    lesson.aConfirme(me)?"En attente du partenaire":!lesson.fin().isAfter(now)?"À confirmer":
                    lesson.date.isAfter(now)?"À venir":"En cours";
            if(!lesson.estAnnulee() && !lesson.estTerminee()){
                if(!lesson.fin().isAfter(now) && !lesson.aConfirme(me))
                    actions.getChildren().add(primary("Confirmer la séance",()->dialog("Confirmer votre présence","Confirmer",()->
                        ()->session.update(e,(db,service,fresh,actor)->{
                            service.confirmer(fresh,fresh.seances.get(n-1),actor);db.confirmation(fresh,n,actor);
                        }),page,"Confirmation enregistrée",note(lesson.competence.nom()+" avec "+u.getNom()+"  ·  "+DATE.format(lesson.date)),
                        note("La seconde confirmation termine la séance"+(lesson.points==0?".":" et transfère "+lesson.points+" SP à "+lesson.enseignant.getNom()+".")))));
                if(e.seances.getFirst().date.isAfter(now) && n==1)
                    actions.getChildren().add(btn("Annuler la réservation","danger",()->dialog("Annuler la réservation","Oui, annuler",()->
                        ()->session.update(e,(db,service,fresh,actor)->{service.annuler(fresh,actor);db.annulation(fresh);}),
                            page,"Réservation annulée",note(lesson.points>0?lesson.points+" SP seront remboursés à "+lesson.apprenant.getNom()+".":"Les deux séances seront annulées."))));
            }
            if(lesson.estTerminee()){
                if(s.reviews.contains(e.id+"/"+n))actions.getChildren().add(chip("Avis envoyé"));
                else actions.getChildren().add(primary("Donner un avis",()->review(e,n,u)));
            }
            actions.getChildren().add(link("Message",()->openChat(u)));
            add(card(row(12,avatar(u.getNom()),grow(col(3,title(lesson.competence.nom()+" avec "+u.getNom()),
                    note("#"+e.id+"."+n+"   ·   "+(lesson.apprenant==me?"J’apprends":"J’enseigne")+"   ·   "+lesson.points+" SP"))),chip(status)),
                    row(10,icon("calendar","#265c4f"),text(DATE.format(lesson.date)+"   ·   "+lesson.duree+" min","caption")),actions));
        }
        if(!found)empty("Pas encore de séance","Après acceptation, le demandeur peut réserver une date depuis Échanges.",
                soft("Trouver un partenaire",()->go(Page.SEARCH)));
    }
    private void review(Echange e,int n,Utilisateur u){
        var stars=select(List.of(5,4,3,2,1),x->"★".repeat(x)+"   "+x+"/5");
        var comment=input("Qu’avez-vous appris ?");
        dialog("Votre avis sur "+u.getNom(),"Publier mon avis",()->{
            int value=stars.getValue();String message=comment.getText().strip();
            return ()->session.update(e,(db,service,fresh,actor)->db.evaluer(fresh,n,actor,value,message));
        },page,"Avis enregistré",field("Note",stars),field("Commentaire",comment));
    }
    private void wallet(){
        var w=me.getPortefeuille();
        add(row(14,metric("wallet",w.getSolde()+" SP","Disponibles","mint"),metric("calendar",w.getPointsBloques()+" SP","Bloqués","peach")),
            note("30 minutes coûtent 10 SP. Les points sont réservés jusqu’à la double confirmation ou l’annulation."),title("Historique des transactions"));
        if(s.transfers.isEmpty())add(note("Aucune transaction pour le moment."));
        for(var t:s.transfers)add(card(row(14,icon("swap","#147459"),grow(col(5,text(label(t.type()),"caption"),
                note(DATE.format(t.date())+"    ·    "+t.source()+(t.source().equals(t.destination())?"":"  →  "+t.destination())))),chip(t.montant()+" SP"))));
    }
    private void profile(){
        var name=input("Nom");name.setText(me.getNom());
        add(card(row(12,avatar(me.getNom()),grow(col(2,title(me.getNom()),note(me.getEmail()))),
                chip(me.reputation()==0?"Aucun avis":String.format(Locale.FRENCH,"★ %.1f / 5",me.reputation()))),
                row(12,grow(name),soft("Enregistrer le nom",()->{
                    var value=name.getText();run(()->session.change((db,snap)->db.renommer(snap.me.getId(),AuthService.nomValide(value))),page,"Nom enregistré");
                }))));
        var skills=card(row(10,grow(title("Mes compétences")),soft("Ajouter une compétence",this::addSkill)));
        for(var c:me.getCompetences())skills.getChildren().add(row(12,grow(text(c.competence().nom(),"caption")),note(label(c.niveau())),chip(label(c.type()))));
        var dates=card(row(10,grow(title("Mes disponibilités")),soft("Ajouter un créneau",this::addTime)));
        for(var d:MatchingService.futures(me))dates.getChildren().add(row(10,icon("calendar","#276350"),note(DATE.format(d.debut())+" – "+d.fin().toLocalTime())));
        add(skills,dates);
    }
    private void addSkill(){
        if(s.skills.findAll().isEmpty()){notifyUser("Aucune compétence dans le catalogue.",true);return;}
        var c=select(s.skills.findAll(),Competence::nom);var level=select(List.of(Niveau.values()),this::label);
        var kind=select(List.of(TypeCompetence.values()),this::label);
        dialog("Ajouter une compétence","Ajouter",()->{
            var item=new UtilisateurCompetence(c.getValue(),level.getValue(),kind.getValue());
            return ()->session.change((db,snap)->db.ajouterCompetence(snap.me,item));
        },page,"Compétence ajoutée",field("Compétence",c),field("Niveau",level),field("Objectif",kind));
    }
    private void addTime(){
        var date=day(); var from=input("18:00"); var to=input("19:00");
        dialog("Nouvelle disponibilité","Ajouter",()->{
            var d=Objects.requireNonNull(date.getValue(),"Choisissez une date");
            var range=new Disponibilite(d.atTime(LocalTime.parse(from.getText())),d.atTime(LocalTime.parse(to.getText())));
            if(!range.debut().isAfter(LocalDateTime.now()))throw new IllegalArgumentException("Choisissez une date future.");
            return ()->session.change((db,snap)->db.disponibilite(snap.me.getId(),range));
        },page,"Créneau enregistré",field("Date",date),row(10,grow(field("Début",from)),grow(field("Fin",to))));
    }

    private void planDialog(Objectif old){
        var goal=input("Ex. Apprendre Python");
        if(old!=null)goal.setText(old.description());
        else if(selectedSkill()!=null)goal.setText("Apprendre "+selectedSkill().nom());
        var level=select(List.of(Niveau.values()),this::label);
        if(old!=null)level.setValue(old.niveau());
        var hours=input("4"); hours.setText(old==null?"4":""+old.heuresParSemaine());
        var weeks=input("Libre"); weeks.setText(old==null?"3":old.semaines()==null?"":""+old.semaines());
        var opt=new CheckBox("Envoyer mon objectif, mon rythme, mon niveau et mes compétences à OpenAI (payant).");
        opt.setWrapText(true);
        boolean online=!Session.DEMO && OpenAIClient.configure();
        dialog(old==null?"Nouveau parcours":"Adapter le parcours","Créer le parcours",()->{
            var objective=new Objectif(goal.getText().strip(),level.getValue(),Integer.parseInt(hours.getText().strip()),
                    weeks.getText().isBlank()?null:Integer.valueOf(weeks.getText().strip()));
            boolean use=online && opt.isSelected();
            planId=0; remaining=false;
            return ()->session.plan(objective,use);
        },Page.PLANS,"Parcours enregistré",field("Objectif sans données personnelles",goal),field("Niveau",level),
                row(14,grow(field("Heures par semaine",hours)),grow(field("Semaines (facultatif)",weeks))),
                online?opt:note("Génération locale, sans appel externe."),note(old==null?"Le programme tient compte de vos compétences.":"La version originale est conservée."));
    }
    private void plans(){
        if(s.plans.isEmpty()){
            empty("Votre premier parcours","Choisissez un objectif et un rythme. Suivez chaque étape à votre façon.",
                    primary("Créer un parcours",()->planDialog(null)));return;
        }
        var picker=select(s.plans,f->"#"+f.id()+"   "+f.parcours().titre());
        picker.setMinWidth(100);
        var f=s.plans.stream().filter(x->x.id()==planId).findFirst().orElse(s.plans.getFirst());
        planId=f.id();picker.setValue(f);
        picker.setOnAction(evt->{planId=picker.getValue().id();remaining=false;render();});
        var p=f.parcours();
        var bar=new ProgressBar(p.calculerProgression()/100);bar.setMaxWidth(Double.MAX_VALUE);
        add(row(12,grow(picker),primary("Nouveau parcours",()->planDialog(null))),
            card(row(10,grow(title(p.titre())),chip(p.origine())),note(p.description()),
                row(12,grow(bar),text(Math.round(p.calculerProgression())+" %","caption")),
                row(10,grow(note(p.minutes()+" min   ·   "+p.semainesEstimees()+" sem. estimées")),
                    soft("Adapter",()->planDialog(p.objectif())),soft(remaining?"Toutes les étapes":"Étapes restantes",()->{remaining=!remaining;render();}))));
        int count=0;
        for(var step:p.etapes()){
            if(remaining && step.getStatut()==StatutEtape.TERMINEE)continue;
            count++;
            var actions=row(10);
            if(step.getStatut()!=StatutEtape.TERMINEE){
                if(step.getStatut()==StatutEtape.A_FAIRE)actions.getChildren().add(soft("Commencer",()->advance(f.id(),step,false)));
                actions.getChildren().add(primary("Terminer",()->advance(f.id(),step,true)));
            }
            var box=card(row(10,grow(title(step.ordre+". "+step.titre)),note(step.minutes+" min"),chip(label(step.getStatut()))),
                    note(step.objectif),text(step.exercice,"caption"));
            for(var name:step.competences){
                var match=s.skills.findAll().stream().filter(c->c.nom().equalsIgnoreCase(name)).findFirst();
                if(match.isEmpty()){box.getChildren().add(note(name+"  ·  hors catalogue"));continue;}
                var c=match.get();var people=s.matches(c);
                box.getChildren().add(row(10,grow(note(name+"   ·   "+(people.isEmpty()?"Aucun partenaire":people.getFirst().candidat().getNom()))),
                        link("Voir les partenaires",()->{skillId=c.id();go(Page.SEARCH);})));
            }
            if(!actions.getChildren().isEmpty())box.getChildren().add(actions);
            add(box);
        }
        if(count==0)add(title("Bravo, toutes les étapes sont terminées !"));
    }
    private void advance(long id,Etape step,boolean end){
        run(()->session.change((db,snap)->new ParcoursDAO(db).avancer(snap.me.getId(),id,step.ordre,end)),
                page,end?"Étape terminée":"Étape démarrée");
    }
    private void chat(BorderPane content){
        var others=s.people.findAll().stream().filter(u->u!=me && (u.etudiantActif() || s.messages.stream().anyMatch(m ->
                m.expediteur().getId().equals(u.getId())||m.destinataire().getId().equals(u.getId())))).toList();
        if(others.isEmpty()){add(note("Aucun autre étudiant pour le moment."));return;}
        var contact=others.stream().filter(u->u.getId()==peerId).findFirst().orElse(others.getFirst());peerId=contact.getId();
        var people=select(others,u->u.getNom()+"   ·   #"+u.getId());
        people.setValue(contact);
        people.setOnAction(e->{peerId=people.getValue().getId();draft="";render();});
        var head=row(14,avatar(contact.getNom()),grow(people),chip(session.live()?"En direct":"MySQL"));
        var history=col(13);history.setPadding(new Insets(14,4,14,4));
        for(var m:s.messages){
            boolean my=m.expediteur().getId().equals(me.getId());
            if(!(my?m.destinataire():m.expediteur()).getId().equals(contact.getId()))continue;
            var bubble=css(col(5,text(m.contenu(),my?"light":"caption"),text(DATE.format(m.dateEnvoi()),my?"stampLight":"stamp")),
                    my?"sent":"received");
            bubble.setMaxWidth(435);
            history.getChildren().add(my?row(0,gap(),bubble):row(0,bubble,gap()));
        }
        if(history.getChildren().isEmpty())history.getChildren().add(note("Dites bonjour à "+contact.getNom()+" pour démarrer la conversation."));
        var feed=scroll(history);VBox.setVgrow(feed,Priority.ALWAYS);
        composer=input("Votre message…");composer.setText(draft);
        var send=primary("Envoyer",()->{
            String msg=composer.getText().strip();
            if(!msg.isEmpty())run(()->session.send(contact.getId(),msg),Page.CHAT,"Message envoyé");
        });
        send.setDisable(!contact.etudiantActif());composer.setDisable(send.isDisabled());
        composer.setOnAction(e->send.fire());
        var convo=card(head,new Separator(),feed,row(10,grow(composer),send));
        convo.setMinHeight(0);
        BorderPane.setMargin(convo,new Insets(3,gutter(),28,gutter()));content.setCenter(convo);
        Platform.runLater(()->feed.setVvalue(1));
    }
    private void admin(){
        switch(page){
            case ADMIN -> {
                add(row(14,metric("profile",""+s.people.findAll().size(),"Utilisateurs","mint"),
                    metric("book",""+s.skills.findAll().size(),"Compétences","peach"),
                    metric("swap",""+s.exchanges.size(),"Échanges","lilac")));
                var stats=card(title("Statistiques générales"));
                for(String line:s.stats.split("\\R"))stats.getChildren().add(note(line));
                add(stats,soft("Consulter l’activité",()->go(Page.REPORTS)));
            }
            case USERS -> {
                var query=input("Rechercher un nom ou une adresse e-mail");
                var results=col(12);
                Runnable filter=()->{
                    results.getChildren().clear();
                    for(var u:s.people.findAll()) {
                        if(!(u.getNom()+" "+u.getEmail()).toLowerCase(Locale.ROOT).contains(query.getText().toLowerCase(Locale.ROOT)))continue;
                        var line=row(12,avatar(u.getNom()),grow(col(3,title(u.getNom()),note(u.getEmail()))),chip(u.actif()?"Actif":"Inactif"));
                        if(u.getRole()==Role.ETUDIANT){
                            String verb=u.actif()?"Désactiver":"Réactiver";
                            line.getChildren().add(soft(verb,()->dialog(verb+" le compte",verb,()->()->session.change((db,snap)->
                                    snap.admin(db).activer(u.getId(),!u.actif())),page,"Compte mis à jour",note(u.getNom()+"   ·   "+u.getEmail()))));
                        }else line.getChildren().add(chip("Admin"));
                        results.getChildren().add(card(line));
                    }
                    if(results.getChildren().isEmpty())results.getChildren().add(note("Aucun résultat"));
                };
                query.textProperty().addListener((o,a,b)->filter.run());filter.run();add(query,results);
            }
            case CATALOG -> {
                add(primary("Ajouter une compétence",()->catalog(null)));
                for(var c:s.skills.findAll())add(card(row(12,grow(title(c.nom())),chip(c.categorie()),soft("Modifier",()->catalog(c)))));
            }
            case REPORTS -> {
                var picker=select(List.of(AdminDAO.Liste.ECHANGES,AdminDAO.Liste.SEANCES,AdminDAO.Liste.TRANSACTIONS,AdminDAO.Liste.AVIS),
                        t->switch(t){case ECHANGES->"Échanges";case SEANCES->"Séances";case TRANSACTIONS->"Transactions";default->"Avis";});
                var items=col(12);
                Runnable show=()->{
                    items.getChildren().clear();
                    for(var report:s.reports.get(picker.getValue())) {
                        var fields=report.split(" \\| ");
                        var line=card(title(picker.getConverter().toString(picker.getValue())+"   #"+fields[0].substring(3)));
                        for(int i=1;i<fields.length;i++){
                            var pair=fields[i].split("=",2);
                            if(pair.length==2)line.getChildren().add(row(10,grow(note(pair[0].replace('_',' '))),text(pair[1],"caption")));
                            else line.getChildren().add(note(fields[i]));
                        }
                        items.getChildren().add(line);
                    }
                    if(items.getChildren().isEmpty())items.getChildren().add(note("Aucune activité enregistrée."));
                };
                picker.setOnAction(evt->show.run());show.run();add(picker,items);
            }
            default -> throw new IllegalStateException();
        }
    }
    private void catalog(Competence c){
        var name=input("Ex. Kotlin");var category=input("Ex. Programmation");
        if(c!=null){name.setText(c.nom());category.setText(c.categorie());}
        dialog(c==null?"Ajouter une compétence":"Modifier la compétence","Enregistrer",()->{
            var n=name.getText();var group=category.getText();
            return ()->session.change((db,snap)->snap.admin(db).catalogue(c==null?0:c.id(),n,group));
        },page,"Catalogue mis à jour",field("Compétence",name),field("Catégorie",category));
    }
}
