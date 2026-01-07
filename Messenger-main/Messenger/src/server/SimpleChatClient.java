package service;

import java.io.*;
import java.net.*;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.ArrayList;
import java.util.List;
import security.CryptoUtils;

public class SimpleChatClient {
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private String username;
    private boolean connected = false;
    private Thread listener;
    private Thread pingThread;
    private BiConsumer<String, String> privateMessageCallback;
    private Map<String, List<String>> chatHistory = new HashMap<>();
    private boolean historyReceived = false; // 👈 NOWA flaga

    public boolean connect(String username) {
        String serverIP = service.AutomaticServerFinder.findServerInNetwork(5000);

        if (serverIP == null) {
            System.out.println("Nie znaleziono serwera. Uruchamiam tryb lokalny.");
            return false;
        }

        return connectToServer(serverIP, 12345, username);
    }

    private boolean connectToServer(String serverIP, int port, String username) {
        try {
            this.username = username;
            System.out.println("Łączenie z serwerem: " + serverIP + ":" + port);

            socket = new Socket(serverIP, port);
            socket.setSoTimeout(60000);

            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            String hello = in.readLine();
            System.out.println("Serwer: " + hello);

            out.println("LOGIN:" + username);

            String response = in.readLine();
            System.out.println("Serwer: " + response);

            if (response != null && response.startsWith("LOGIN_OK")) {
                connected = true;
                startListening();
                startPingThread();

                // NIE wysyłaj GET_HISTORY - serwer sam wyśle historię
                return true;
            }

        } catch (Exception e) {
            System.out.println("Nie można połączyć z serwerem: " + e.getMessage());
        }
        return false;
    }

    public List<String> getChatHistory(String user) {
        return chatHistory.getOrDefault(user, new ArrayList<>());
    }

    private void startListening() {
        listener = new Thread(() -> {
            try {
                String message;
                while (connected && (message = in.readLine()) != null) {
                    System.out.println("Otrzymano: " + message);

                    if (message.startsWith("PRIVATE_MSG:")) {
                        String[] parts = message.split(":", 3);
                        if (parts.length == 3) {
                            String decrypted = CryptoUtils.decrypt(parts[2]);
                            privateMessageCallback.accept(parts[1], decrypted);

                            // Zapisz do historii
                            chatHistory
                                    .computeIfAbsent(parts[1], k -> new ArrayList<>())
                                    .add("[" + parts[1] + "]: " + decrypted);
                        }
                    }
                    else if (message.startsWith("HISTORY:")) {
                        // 👈 Tylko jeśli jeszcze nie otrzymaliśmy historii
                        if (!historyReceived) {
                            String historyData = message.substring(8);
                            String[] parts = historyData.split("\\|", 4);
                            if (parts.length == 4) {
                                String from = parts[1];
                                String to = parts[2];
                                String decrypted = CryptoUtils.decrypt(parts[3]);

                                String chatUser = from.equals(username) ? to : from;

                                List<String> userHistory = chatHistory.computeIfAbsent(chatUser, k -> new ArrayList<>());
                                String displayMsg = "[" + from + "]: " + decrypted;

                                // Sprawdź czy nie ma już takiej wiadomości
                                if (!userHistory.contains(displayMsg)) {
                                    userHistory.add(displayMsg);
                                }
                            }
                        }
                    }
                    else if (message.startsWith("LOGIN_OK")) {
                        // Po LOGIN_OK serwer sam wyśle historię, ustaw flagę
                        historyReceived = true;
                    }
                    else if (message.startsWith("USER_ONLINE:")) {
                        String user = message.substring(12);
                        System.out.println(user + " jest teraz online");
                    }
                    else if (message.startsWith("USER_OFFLINE:")) {
                        String user = message.substring(13);
                        System.out.println(user + " wyszedł");
                    }
                    else if (message.startsWith("ONLINE_LIST:")) {
                        String users = message.substring(12);
                        System.out.println("Online użytkownicy: " + users);
                    }
                    else if (message.equals("PONG")) {
                        System.out.println("Pong od serwera");
                    }
                }
            } catch (SocketTimeoutException e) {
                System.out.println("Timeout połączenia - serwer nie odpowiada");
            } catch (IOException e) {
                System.out.println("Utracono połączenie z serwerem: " + e.getMessage());
            } finally {
                connected = false;
                System.out.println("Połączenie zamknięte");
            }
        });
        listener.start();
    }

    private void startPingThread() {
        pingThread = new Thread(() -> {
            while (connected) {
                try {
                    Thread.sleep(30000);
                    if (connected && out != null) {
                        out.println("PING");
                        System.out.println("Wysłano ping do serwera");
                    }
                } catch (InterruptedException e) {
                    break;
                } catch (Exception e) {
                    System.out.println("Błąd wysyłania ping: " + e.getMessage());
                    connected = false;
                    break;
                }
            }
        });
        pingThread.setDaemon(true);
        pingThread.start();
    }

    public void sendPrivateMessage(String toUser, String text) {
        if (connected && out != null) {
            String encrypted = CryptoUtils.encrypt(text);
            out.println("PRIVATE:" + toUser + ":" + encrypted);

            chatHistory
                    .computeIfAbsent(toUser, k -> new ArrayList<>())
                    .add("[" + username + "]: " + text);
        }
    }

    public void setPrivateMessageCallback(BiConsumer<String, String> callback) {
        this.privateMessageCallback = callback;
    }

    public void disconnect() {
        connected = false;
        if (out != null) {
            out.println("LOGOUT");
        }
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public boolean isConnected() {
        return connected;
    }

    public String getUsername() {
        return username;
    }
}