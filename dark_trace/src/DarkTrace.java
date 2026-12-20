/*
 * DarkTrace.java
 *
 * Entry point of DarkTrace
 */

import ui.MainUI;

import javax.swing.SwingUtilities;

public class DarkTrace {

    public static void main(String[] args) {

        // Launch the GUI on the Swing event thread
        SwingUtilities.invokeLater(MainUI::new);
    }
}
