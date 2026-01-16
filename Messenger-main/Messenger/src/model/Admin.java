package model;

import java.io.*;

public class Admin extends User {

    public Admin(String username, String password) {
        super(username, password);
    }

    @Override
    public String getRole() {
        return "ADMIN";
    }

    @Override
    public String toFileString() {
        return username + ";" + password + ";admin";
    }

    public boolean generateReport() {
        try {
            File dataDir = new File("Messenger/data");
            if (!dataDir.exists()) {
                dataDir.mkdirs();
            }

            String timestamp = String.valueOf(System.currentTimeMillis());
            String reportFileName = "Messenger/data/system_report_" + timestamp + ".txt";

            try (PrintWriter pw = new PrintWriter(new FileWriter(reportFileName))) {
                pw.println("=== RAPORT SYSTEMU MESSENGER ===");
                pw.println("Wygenerowano: " + new java.util.Date());
                pw.println("Administrator: " + username);
                pw.println();

                pw.println("=== STATYSTYKI UŻYTKOWNIKÓW ===");
                int userCount = countUsers();
                pw.println("Liczba zarejestrowanych użytkowników: " + userCount);

                pw.println("\n=== STATYSTYKI GRUP ===");
                int groupCount = countGroups();
                pw.println("Liczba utworzonych grup: " + groupCount);

                pw.println("\n=== OSTATNIE AKTYWNOŚCI ===");
                addRecentActivities(pw);

                pw.println("\n=== KONIEC RAPORTU ===");

                System.out.println("Wygenerowano raport: " + reportFileName);
                return true;
            }
        } catch (IOException e) {
            System.err.println("Błąd podczas generowania raportu: " + e.getMessage());
            return false;
        }
    }

    private int countUsers() {
        int count = 0;
        File usersFile = new File("Messenger/data/users.txt");

        if (!usersFile.exists()) return 0;

        try (BufferedReader br = new BufferedReader(new FileReader(usersFile))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (!line.startsWith("group:") && !line.trim().isEmpty()) {
                    count++;
                }
            }
        } catch (IOException e) {
            System.err.println("Błąd odczytu users.txt: " + e.getMessage());
        }

        return count;
    }

    private int countGroups() {
        int count = 0;
        File usersFile = new File("Messenger/data/users.txt");

        if (!usersFile.exists()) return 0;

        try (BufferedReader br = new BufferedReader(new FileReader(usersFile))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith("group:")) {
                    count++;
                }
            }
        } catch (IOException e) {
            System.err.println("Błąd odczytu users.txt: " + e.getMessage());
        }

        return count;
    }

    private void addRecentActivities(PrintWriter pw) {
        File reportFile = new File("Messenger/data/raport.txt");

        if (!reportFile.exists()) {
            pw.println("Brak danych w logach systemowych.");
            return;
        }

        try (BufferedReader br = new BufferedReader(new FileReader(reportFile))) {
            String line;
            java.util.List<String> lastLines = new java.util.ArrayList<>();

            while ((line = br.readLine()) != null) {
                lastLines.add(line);
                if (lastLines.size() > 20) {
                    lastLines.remove(0);
                }
            }

            for (int i = lastLines.size() - 1; i >= 0; i--) {
                pw.println(lastLines.get(i));
            }

        } catch (IOException e) {
            pw.println("Błąd odczytu logów systemowych.");
        }
    }

}