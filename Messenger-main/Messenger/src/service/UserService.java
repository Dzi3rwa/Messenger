package service;

import model.User;
import model.Admin;
import java.io.*;
import java.util.*;

public class UserService {
    private static final String FILE = "Messenger/data/users.txt";
    private static final String ONLINE_DIR = "Messenger/data/online/";
    private List<User> users = new ArrayList<>();

    public UserService() {
        load();
    }

    public void load() {
        try (BufferedReader br = new BufferedReader(new FileReader(FILE))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (!line.trim().isEmpty()) {
                    if (line.startsWith("group:")) {
                        continue;
                    }

                    String[] parts = line.split(";");
                    if (parts.length >= 2) {
                        String username = parts[0];
                        String password = parts[1];

                        if (parts.length >= 3 && "admin".equals(parts[2])) {
                            users.add(new Admin(username, password));
                        } else {
                            users.add(new User(username, password));
                        }
                    }
                }
            }
        } catch (IOException e) {
            System.out.println("Brak pliku users.txt lub błąd odczytu");
        }
    }

    public boolean register(String u, String p) {
        for (User user : users)
            if (user.getUsername().equals(u))
                return false;

        User user = new User(u, p);
        users.add(user);

        try (PrintWriter pw = new PrintWriter(new FileWriter(FILE, true))) {
            pw.println(user.toFileString());
        } catch (IOException e) {
            e.printStackTrace();
        }
        return true;
    }

    public boolean registerAdmin(String u, String p) {
        for (User user : users)
            if (user.getUsername().equals(u))
                return false;

        Admin admin = new Admin(u, p);
        users.add(admin);

        try (PrintWriter pw = new PrintWriter(new FileWriter(FILE, true))) {
            pw.println(admin.toFileString());
        } catch (IOException e) {
            e.printStackTrace();
        }
        return true;
    }

    public User login(String u, String p) {
        for (User user : users) {
            if (user.getUsername().equals(u) && user.checkPassword(p)) {
                return user;
            }
        }
        return null;
    }

    public boolean isAdmin(String username) {
        for (User user : users) {
            if (user.getUsername().equals(username)) {
                return user instanceof Admin;
            }
        }
        return false;
    }

    public void reload() {
        users.clear();
        load();
    }

    public boolean isUserOnline(String username) {
        if (username == null || username.isEmpty()) {
            return false;
        }

        File onlineFile = new File(ONLINE_DIR + username + ".online");
        if (!onlineFile.exists()) {
            return false;
        }

        long lastModified = onlineFile.lastModified();
        long currentTime = System.currentTimeMillis();
        return (currentTime - lastModified) < 30000;
    }

    public void updateUserOnlineStatus(String username) {
        try {
            File onlineDir = new File(ONLINE_DIR);
            if (!onlineDir.exists()) {
                onlineDir.mkdirs();
            }

            File onlineFile = new File(ONLINE_DIR + username + ".online");
            onlineFile.createNewFile();
        } catch (IOException e) {
            System.err.println("Błąd aktualizacji statusu online: " + e.getMessage());
        }
    }

    public void removeUserOnlineStatus(String username) {
        File onlineFile = new File(ONLINE_DIR + username + ".online");
        if (onlineFile.exists()) {
            onlineFile.delete();
        }
    }

    public List<String> getOnlineUsers() {
        List<String> onlineUsers = new ArrayList<>();
        File onlineDir = new File(ONLINE_DIR);

        if (!onlineDir.exists()) {
            return onlineUsers;
        }

        File[] files = onlineDir.listFiles((dir, name) -> name.endsWith(".online"));
        if (files != null) {
            long currentTime = System.currentTimeMillis();
            for (File file : files) {
                if (currentTime - file.lastModified() < 30000) {
                    String username = file.getName().replace(".online", "");
                    onlineUsers.add(username);
                } else {
                    file.delete();
                }
            }
        }

        return onlineUsers;
    }
}