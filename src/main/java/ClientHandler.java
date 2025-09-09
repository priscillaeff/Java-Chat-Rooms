import java.io.*;
import java.net.Socket;
import java.util.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.CopyOnWriteArrayList;

public class ClientHandler implements Runnable{

    public static final List<ClientHandler> clientHandlers = new CopyOnWriteArrayList<>();
    private static final String CHAT_FILE = "chat_history.txt";
    private final Socket jack; //client socket
    private BufferedReader reader;
    private BufferedWriter writer;
    private String clientName; //client username
    private String clientID; //client's unique id
    private static final Map<String, MessageData> messageContent = new LinkedHashMap<>();
    private String lastMessageID = null; //stores last message

    //constructor to initialize client handler with socket
    public ClientHandler(Socket jack) {
        this.jack = jack;
        try{
            initializeStreams(); //set input/output stream
            this.clientID = generateClientID(); //generate unique client id
                this.clientName = getClientName(); //read client's name from output
            sendClientID(); //send generated id to client
            addClient(); //add client to list
            joinClients(); //tell other user about new client
        } catch(IOException e){
            closeAll();
        }
    }

    @Override
    public void run() {
        String message;
        while(jack.isConnected()){
            try{
                message = reader.readLine();
                if (message != null) {
                    //search function if #search
                    if (message.startsWith("#search")) {
                        searchCommand(message);
                    }
                    //print-receiver function
                    else if (message.startsWith("#[print-receiver]")) {
                        printReceiverCommand(message);
                    }
                    else {
                        //treat normal message
                        String formattedMessage = message.replaceFirst(clientName + ": ", "");
                        broadcastMessage(clientName + "#" + clientID + ": " + formattedMessage);
                    }
                }
            } catch (IOException e) {
                closeAll();
                break;
            }
        }
    }

    //initializes IO stream for client
    private void initializeStreams() throws IOException {
        this.reader = new BufferedReader(new InputStreamReader(jack.getInputStream()));
        this.writer = new BufferedWriter(new OutputStreamWriter(jack.getOutputStream()));
    }

    //get client name (read the first input line)
    private String getClientName() throws IOException {
        return reader.readLine();
    }

    //send the random ID to client
    private void sendClientID() throws IOException {
        writer.write("Your ID: " + clientID + "\r\n");
        writer.flush();
    }

    //add client to active client list
    private void addClient(){
        clientHandlers.add(this);
    }

    //send chat history to new client and notify all client about the new client
    private void joinClients() throws IOException {
        sendChatHistory();
        //collect online clients
        StringBuilder onlineUsers = new StringBuilder();
        synchronized(clientHandlers) {
            for (ClientHandler clientHandler : clientHandlers) {
                if (!clientHandler.clientID.equals(this.clientID)) {
                    onlineUsers.append(clientHandler.clientName).append("#").append(clientHandler.clientID).append("\n");
                }
            }
        }
        //displaying who is online
        if (onlineUsers.length() == 0) {
            writer.write("No other users\n");
            writer.newLine();
        } else{
            writer.write("Online users:\n");
            writer.write(onlineUsers.toString());
            writer.newLine();
        }
        writer.flush();

        String join = "--> " + clientName + "#" + clientID + " joined the chat!";
        broadcastMessage(join); //broadcast join message to all client

        Notification.playSound();

    }


    //broadcast message to all clients
    public void broadcastMessage(String message) throws IOException {
        String formattedMessage = "[" + getCurrentTime() + "] " + message;
        Set<Receiver> messageReceivers = new HashSet<>();

        //generate message id and store last message
        String messageID = generateMessageID();
        this.lastMessageID = messageID;

        synchronized(clientHandlers) {
            for (ClientHandler clientHandler : clientHandlers) {
                try {
                    if (!clientHandler.clientID.equals(this.clientID)) {
                        clientHandler.writer.write(formattedMessage);
                        clientHandler.writer.newLine();
                        clientHandler.writer.flush();

                        messageReceivers.add(new Receiver(clientHandler.clientName, clientHandler.clientID)); //add client to receiver set
                    }
                } catch (IOException e) {
                    closeAll();
                }
            }
        }
        //if no other clients online, set receiver empty
        if (messageReceivers.isEmpty()) {
            messageReceivers = new HashSet<>();
        }

        String cleanMessage = message.replaceFirst(clientName + "#" + clientID + ": ", "");

        //save message content
        synchronized (messageContent) {
            messageContent.put(messageID, new MessageData(cleanMessage, messageReceivers, this.clientID));
        }

        saveChatHistory(formattedMessage);
        //notification
        Notification.playSound();
    }

    //send chat history to new client
    private void sendChatHistory(){
        String history = Server.loadChatHistory();
        try{
            if (!history.isEmpty()) {
                writer.write("Chat History: \n");
                writer.write(history);
                writer.newLine();
            }
            writer.flush();
        } catch(IOException e){
            e.printStackTrace();
        }
    }

    //handle search keyword
    private void searchCommand(String command) throws IOException {
        String word = command.substring(8).trim();
        String searchResult = searchChat(word);
            if (searchResult.isEmpty()) {
                writer.write("No results for: " + word + "\n");
            } else {
                writer.write("Search results for: " + word + "\n");
                writer.write(searchResult);
            }
            writer.newLine();
            writer.flush();
        Notification.playSound();
    }

    //search chat history based on word wanted
    private String searchChat(String word) {
        StringBuilder results = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new FileReader(CHAT_FILE))) {
            String line;
            while ((line =br.readLine()) != null) {
                if (line.toLowerCase().contains(word.toLowerCase())) {
                    String cleanLine = line.replaceAll("^[0-9]+\\s*", "").trim();
                    results.append(cleanLine).append("\n");
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return results.toString();
    }

    //handle [print-receiver] --> a lot of cases (details in video)
    //cases: normal message (word and phrase), after someone leaves, never sent message,
    // resending message after someone leaves, when no one else online
    private void printReceiverCommand(String command) {
        String searchWord = command.substring("#[print-receiver]".length()).trim(); // Extract the search word
        boolean messageFound = false;
        try {
            synchronized (messageContent) {
                List<Map.Entry<String, MessageData>> entryList = new ArrayList<>(messageContent.entrySet());
                Collections.reverse(entryList);

                for (Map.Entry<String, MessageData> entry : entryList) {
                    String messageID = entry.getKey();
                    MessageData messageData = entry.getValue();
                    //contain word
                    if (messageData.getMessage().equals(searchWord) && messageData.getSenderID().equals(this.clientID)) {
                        Set<Receiver> messageReceivers = messageData.getReceivers();
                        if (messageReceivers != null && !messageReceivers.isEmpty()) {
                            writer.write("Receivers for \"" + searchWord + "\": \n");
                            for (Receiver receiver : messageReceivers) {
                                    writer.write(receiver.toString() + "\n");
                            }
                        } else {
                            writer.write("No receivers for \"" + searchWord + "\"\n");
                        }
                        messageFound = true;
                        break;
                    }
                }
            }

            if (!messageFound) {
                writer.write("No message \"" + searchWord + "\"\n");
            }
            writer.newLine();
            writer.flush();
        } catch (IOException e) {
            e.printStackTrace();
        }
        Notification.playSound();
    }

    //save chat history in file
    private String saveChatHistory(String message) {
        String messageID = generateMessageID();
        lastMessageID = messageID;

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(CHAT_FILE, true))) {
            writer.write(message);
            writer.newLine();
        } catch (IOException e) {
            e.printStackTrace();
        }
        return messageID;
    }

    //generates message ID
    //so, even if the same word appear, it counted as different because of id (for better print-receiver command)
    private String generateMessageID(){
        return UUID.randomUUID().toString();
    }

    //generates a 5-digit ID
    private String generateClientID(){
        return String.format("%05d", new Random().nextInt(100000));
    }

    //return current time in format
    private String getCurrentTime(){
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM - HH:mm:ss");
        return LocalDateTime.now().format(formatter);
    }

    //remove client from the list and broadcast other clients
    public void removeClient() {
        synchronized (clientHandlers) {
            clientHandlers.remove(this); // Remove the client from the list
        }
        try {
            broadcastMessage("--> " + clientName + "#" + clientID + " has left the chat.");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    //close all connections for a client
    public void closeAll(){
        removeClient();
        try{
            if(reader != null) reader.close();
            if(writer != null) writer.close();
            if(jack != null) jack.close();
        } catch(IOException e){
            e.printStackTrace();
        }

        System.out.println("Client " + clientName + "#" + clientID + " disconnected.");

    }
}