package com.musicplaylist;

import com.musicplaylist.database.DBConnection;
import com.musicplaylist.ui.AuthFrame;

import javax.swing.*;
import java.io.File;

public class Main {

    public static void main(String[] args) {
        System.out.println("Updated music playlist engine");
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                try {
                    DBConnection.loadConfig();
                    UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());

                    if (!DBConnection.testConnection()) {
                        boolean ok = DBConnection.promptForPassword();
                        if (!ok || !DBConnection.testConnection()) {
                            JOptionPane.showMessageDialog(null,
                                    "Access denied for MySQL user '" + DBConnection.getUser() + "'.\n\n" +
                                    "Please enter your MySQL root password in the file:\n" +
                                    new File(DBConnection.CONFIG_FILE).getAbsolutePath() + "\n\n" +
                                    "Example line in db.properties:\n" +
                                    "db.password=your_actual_password",
                                    "MySQL Password Required", JOptionPane.WARNING_MESSAGE);
                            return;
                        }
                    }

                    DBConnection.ensureSchemaUpdates();
                    new AuthFrame().setVisible(true);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(null,
                            "Cannot start MelodyDesk. Please check MySQL setup and credentials.\n" + ex.getMessage(),
                            "Startup Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });
    }
}
