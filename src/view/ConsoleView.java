package view;

import java.util.Scanner;

public class ConsoleView {
    public static class FinSaisie extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    private final java.io.Console console = System.console();
    private final Scanner scanner = console == null ? new Scanner(System.in) : null;

    public String secret(String prompt) {
        if (console == null) return lire(prompt);
        char[] chars = console.readPassword("%s", prompt);
        if (chars == null) throw new FinSaisie();
        try {
            return new String(chars);
        } finally {
            java.util.Arrays.fill(chars, ' ');
        }
    }

    public void afficher(String texte) {
        System.out.println(texte);
    }

    public String lire(String prompt) {
        if (console != null) {
            String ligne = console.readLine("%s", prompt);
            if (ligne == null) throw new FinSaisie();
            return ligne;
        }
        System.out.print(prompt);
        if (!scanner.hasNextLine()) throw new FinSaisie();
        return scanner.nextLine();
    }
}
