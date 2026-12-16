package pc;

import java.nio.charset.StandardCharsets;

/**
 * Adds the PC port's special thanks to the end of the game's own About page (main menu, About).
 * The page is found by the names it has in every language; "|" is a new line in the game's texts.
 */
final class Credits {
    private Credits() { }

    private static final String[] NAMES = {"Ans-kun", "HNNobody", "Claude"};

    static byte[] add(String fileName, byte[] file) {
        String text = new String(file, StandardCharsets.ISO_8859_1);
        String[] pages = text.split("\\[\r\n", -1);
        for (int i = 0; i < pages.length; i++) {
            if (pages[i].contains("Marvel Characters") && pages[i].contains("Javaground") && pages[i].indexOf('|') >= 0) {
                pages[i] = pages[i] + "||PC port|" + thanks(fileName) + "|" + String.join("|", NAMES);
                return String.join("[\r\n", pages).getBytes(StandardCharsets.ISO_8859_1);
            }
        }
        return file;
    }

    private static String thanks(String fileName) {
        String f = fileName.toUpperCase();
        if (f.contains("FR.UTF")) return "Remerciements :";
        if (f.contains("DE.UTF")) return "Besonderer Dank:";
        if (f.contains("ES.UTF")) return "Agradecimientos:";
        if (f.contains("IT.UTF")) return "Ringraziamenti:";
        if (f.contains("PO.UTF")) return "Agradecimentos:";
        return "Special thanks:";
    }
}
