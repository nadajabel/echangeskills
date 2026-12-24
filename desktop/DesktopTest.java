package desktop;

import javafx.application.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.stage.Stage;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import java.util.*;
import java.util.concurrent.*;

import static desktop.DesktopWindow.Page.*;

// Exercises the actual JavaFX controls, exclusively on the launcher's temporary schema.
public final class DesktopTest extends Application {
    private static Throwable error;
    private DesktopWindow sara,omar,coach;
    private static final long TIMEOUT=30_000;
    private static <T> T fx(Callable<T> task) throws Exception {
        var f=new FutureTask<T>(task);
        Platform.runLater(f);
        return f.get(TIMEOUT,TimeUnit.MILLISECONDS);
    }
    private static void idle(DesktopWindow w) throws Exception {
        long end=System.currentTimeMillis()+TIMEOUT;
        while(fx(()->w.busy)){
            if(System.currentTimeMillis()>end)throw new AssertionError("Timeout");
            Thread.sleep(50);
        }
        fx(()->{w.root.applyCss();w.root.layout();return null;});
    }
    private static <T extends Node> List<T> visible(DesktopWindow w,Class<T> type){
        return w.root.lookupAll("*").stream().filter(type::isInstance).map(type::cast).filter(x->{
            for(Node a=x;a!=null;a=a.getParent())if(!a.isVisible() || a.isDisabled())return false;
            return true;
        }).toList();
    }
    private static void click(DesktopWindow w,String label)throws Exception{
        idle(w);
        fx(()->{
            var buttons=visible(w,Button.class);
            buttons.stream().filter(b->b.getText().equals(label)).findFirst().orElseThrow(()->new AssertionError(
                "Missing "+label+" on "+w.page+" "+buttons.stream().map(Button::getText).toList()+" "+
                        visible(w,Label.class).stream().map(Label::getText).toList())).fire();
            return null;
        });
        idle(w);
    }
    private static void expect(DesktopWindow w,String value)throws Exception{
        idle(w);
        var labels=fx(()->visible(w,Label.class).stream().map(Label::getText).toList());
        if(labels.stream().noneMatch(x->x.contains(value)))throw new AssertionError(value+" missing from "+labels);
    }
    private static void type(DesktopWindow w,String... values)throws Exception{
        fx(()->{
            var fields=visible(w,TextField.class).stream().filter(TextField::isEditable).toList();
            for(int i=0;i<values.length;i++)fields.get(i).setText(values[i]);
            return null;
        });
    }
    private static void shot(DesktopWindow w,String name)throws Exception{
        idle(w);
        fx(()->{
            var image=w.root.snapshot(null,null);
            int width=(int)image.getWidth(),height=(int)image.getHeight();
            var pixels=new int[width*height];
            image.getPixelReader().getPixels(0,0,width,height,PixelFormat.getIntArgbInstance(),pixels,0,width);
            var data=new BufferedImage(width,height,BufferedImage.TYPE_INT_ARGB);
            data.setRGB(0,0,width,height,pixels,0,width);
            ImageIO.write(data,"png",new File("out/desktop/"+name+".png"));
            return null;
        });
    }
    private static void refresh(DesktopWindow w)throws Exception {
        fx(()->{w.go(w.page);return null;});idle(w);
    }
    private void test()throws Exception{
        shot(sara,"login");
        click(sara,"Sara");click(omar,"Omar");click(coach,"Coach");
        if(sara.page!=HOME || omar.page!=HOME || coach.page!=ADMIN)throw new AssertionError("Login failed");
        shot(sara,"home");
        fx(()->{sara.root.resize(935,595);return null;});
        shot(sara,"compact");
        fx(()->{sara.root.resize(1210,805);return null;});
        click(sara,"Créer un parcours  →");shot(sara,"form");click(sara,"Créer le parcours");
        click(sara,"Commencer");click(sara,"Terminer");expect(sara,"33 %");shot(sara,"plans");
        click(sara,"Adapter");click(sara,"Créer le parcours");
        if(sara.s.plans.size()!=2)throw new AssertionError("Adaptation");
        System.out.println("OK login, creation, progress, adaptation");
        click(sara,"Partenaires");expect(sara,"100 %");click(sara,"Proposer un échange");click(sara,"Envoyer la demande");
        click(omar,"Échanges");click(omar,"Accepter");refresh(sara);click(sara,"Réserver");click(sara,"Réserver");
        expect(sara,"À venir");click(sara,"Annuler la réservation");click(sara,"Oui, annuler");
        expect(sara,"Annulée");
        click(sara,"Partenaires");click(sara,"Proposer un échange");
        fx(()->{visible(sara,ComboBox.class).getFirst().getSelectionModel().selectLast();return null;});
        click(sara,"Envoyer la demande");click(omar,"Échanges");click(omar,"Accepter");
        refresh(sara);click(sara,"Réserver");click(sara,"Réserver");
        click(sara,"Portefeuille");expect(sara,"40 SP");expect(sara,"0 SP");
        click(sara,"Séances");click(sara,"Annuler la réservation");click(sara,"Oui, annuler");
        click(sara,"Portefeuille");expect(sara,"Remboursement");expect(sara,"20 SP");click(sara,"Séances");
        click(sara,"Confirmer la séance");click(sara,"Confirmer");click(omar,"Séances");click(omar,"Confirmer la séance");click(omar,"Confirmer");
        refresh(sara);click(sara,"Donner un avis");type(sara,"Merci");click(sara,"Publier mon avis");
        click(omar,"Portefeuille");expect(omar,"60 SP");expect(omar,"Transfert");shot(omar,"wallet");
        System.out.println("OK matching, booking, cancellation, confirmations, transfer and rating");
        click(sara,"Messages");click(omar,"Messages");type(sara,"Bonjour Omar");click(sara,"Envoyer");
        Thread.sleep(1200);expect(omar,"Bonjour Omar");shot(omar,"chat");
        click(sara,"Mon profil");click(sara,"Ajouter un créneau");type(sara,"18:00","19:00");click(sara,"Ajouter");expect(sara,"18:00");
        click(coach,"Catalogue");click(coach,"Ajouter une compétence");type(coach,"Kotlin","Programmation");click(coach,"Enregistrer");expect(coach,"Kotlin");
        click(coach,"Activité");expect(coach,"Échanges");
        click(coach,"Utilisateurs");expect(coach,"Sara");
        click(sara,"Déconnexion");click(sara,"Pas encore de compte ?  S’inscrire");type(sara,"Lina","lina@example.org","example123");click(sara,"Créer mon compte");
        expect(sara,"Bonjour, Lina");
        refresh(coach);type(coach,"Lina");click(coach,"Désactiver");click(coach,"Désactiver");
        refresh(sara);expect(sara,"Bon retour");
        type(coach,"Lina");click(coach,"Réactiver");click(coach,"Réactiver");
        type(sara,"lina@example.org","example123");click(sara,"Se connecter");expect(sara,"Bonjour, Lina");
        System.out.println("OK live messaging, profile, admin, registration");
    }
    public void start(Stage stage){
        if(!Session.DEMO)throw new IllegalStateException("Requires practice.ps1 DesktopTest");
        Platform.setImplicitExit(false);
        sara=new DesktopWindow(stage);omar=new DesktopWindow(new Stage());coach=new DesktopWindow(new Stage());
        Thread.startVirtualThread(()->{
            try{test();}catch(Throwable t){error=t;t.printStackTrace();}
            finally{Platform.exit();}
        });
    }
    public static void main(String[] args){ launch(args);if(error!=null)System.exit(1); }
}
