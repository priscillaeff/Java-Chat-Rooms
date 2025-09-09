import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.ArrayList;

public class Server {

    //list to start connected client
    private static final List<ClientHandler> clientHandlers = new ArrayList<>();

    //file name for chat history storage
    private static final String CHAT_FILE = "chat_history.txt";

    //server socket for accepting client connections
    private ServerSocket listeningSocket;

    //constructor to initialize the server
    public Server(ServerSocket listeningSocket) {
        this.listeningSocket = listeningSocket;
    }

    //Start accept clients connections
    public void startServer() {
        try {
            while (!listeningSocket.isClosed()) {
                Socket jack = listeningSocket.accept(); //accept client
                System.out.println("A new client has connected!");

                //client handler
                ClientHandler clientHandler = new ClientHandler(jack);

                synchronized (clientHandlers) { //add client handler to list of active clients
                    clientHandlers.add(clientHandler);
                }
                //start new thread for client
                Thread clientThread = new Thread(clientHandler);
                clientThread.start();
            }
        } catch(IOException e) {
            System.err.println("Error accepting client connection!");
        } finally{
            shutdownServer(); //shutdown properly
        }
    }
    //remove disconnected client from list
    public static synchronized void removeClient(ClientHandler clientHandler) {
        synchronized (clientHandlers) {
            clientHandlers.remove(clientHandler);
        }
    }
    //save messages to CHAT_HISTORY file (it's automatically saved)
    public static synchronized void saveChatHistory(String message) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(CHAT_FILE, true))) {
            writer.write(message);
            writer.newLine();
        } catch(IOException e){
            System.err.println("Error saving chat history!");
        }
    }

    //load chat history and send to client
    public static String loadChatHistory() {
        StringBuilder chatHistory = new StringBuilder();
        File chatHistoryFile = new File(CHAT_FILE);
        if (chatHistoryFile.exists()) { //check if the file exist
            try (BufferedReader reader = new BufferedReader(new FileReader(CHAT_FILE))) {
                String line;
                while ((line = reader.readLine()) != null){
                    chatHistory.append(line).append("\n");
                }
            } catch(IOException e){
                System.err.println("Error loading chat history!");
            }
        }
        return chatHistory.toString();
    }

    //shutdown server
    public void shutdownServer() {
        try {
            if (listeningSocket != null && !listeningSocket.isClosed()) {
                listeningSocket.close();
                System.out.println("Server shut down. ");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    //main method to start server
    public static void main (String[]args) throws IOException {
            ServerSocket listeningSocket = new ServerSocket(1004); //create server socket on port 1004
            Server server = new Server(listeningSocket);
            System.out.println("Chat Room Server started...");
            server.startServer();
    }
}