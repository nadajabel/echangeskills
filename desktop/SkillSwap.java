package desktop;

import javafx.application.Application;
import javafx.stage.Stage;

public final class SkillSwap extends Application {
    private network.Server chat;
    @Override public void start(Stage stage) {
        if (!Session.DEMO && !"off".equals(System.getenv("SKILLSWAP_CHAT"))) {
            try {
                chat=new network.Server(network.Server.portConfigure());
                Thread.startVirtualThread(() -> {
                    try { chat.ecouter(); } catch (java.io.IOException ignored) { }
                });
            } catch (java.io.IOException | IllegalArgumentException alreadyRunning) {
                // Connect to an existing local server or use the database fallback.
            }
        }
        new DesktopWindow(stage).show();
    }
    @Override public void stop() throws Exception { if(chat!=null) chat.close(); }
    public static void main(String[] args) { launch(args); }
}
