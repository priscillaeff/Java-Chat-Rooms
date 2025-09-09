import java.io.*;
import java.net.Socket;
import java.util.Scanner;

public class Client {

    private Socket jack;
    private BufferedReader reader;
    private BufferedWriter writer;
    private String username;

    //constructor to initialize client with socket and username
    public Client(Socket jack, String username) {
        this.jack = jack;
        this.username = username;
        try{
            this.writer = new BufferedWriter(new OutputStreamWriter(jack.getOutputStream()));
            this.reader = new BufferedReader(new InputStreamReader(jack.getInputStream()));

            sendUsername(); //send name to server

        } catch(IOException e){
            closeAll();
        }
    }

    //method to send username to server
    private void sendUsername() throws IOException {
        if(username != null && !username.isEmpty()){
            try{
                writer.write(username);
                writer.newLine();
                writer.flush(); //make sure data sent immediately
            } catch(IOException e){
                closeAll(); //close if an error occured
            }
        } else{
            closeAll(); //close if username is invalid
        }
    }

    //method to send messages
    public void sendMessage(){
        try (Scanner userInput = new Scanner(System.in)) {
            while (jack.isConnected()) {
                String message = userInput.nextLine();

                if (message.startsWith("#search")){ //if the message is a search command
                    writer.write(message);
                    writer.newLine();
                    writer.flush();
                } else if (message.startsWith("#[print-receiver]")){ //if the message is a print-receiver command
                    writer.write(message);
                    writer.newLine();
                    writer.flush();
                }else{
                    writer.write(username + ": " + message); //normal message
                    writer.newLine();
                    writer.flush();
                }
            }
        } catch(IOException e) {
            closeAll();
        }
    }

    // method to listen messages from server
    public void listenMessage() {
        new Thread(() -> { //start new thread for listening message
            String fromServer;
            while (jack.isConnected()) {
                try {
                    fromServer = reader.readLine(); //read message from server
                    System.out.println(fromServer); //print received message
                } catch (IOException e) {
                    closeAll();
                    break;
                }
            }
        }).start();
    }

    //method to close all (reader, writer, socket)
    public void closeAll(){
        try{
            if(reader != null) reader.close();
            if(writer != null) writer.close();
            if(jack != null) jack.close();
        } catch(IOException e){
            e.printStackTrace();
        }
    }

    //main method to start client
    public static void main(String[] args) throws IOException {
        Scanner userInput = new Scanner(System.in);
        System.out.print("Enter your username: ");
        String username = userInput.nextLine();

        //username not empty
        if(username != null && !username.isEmpty()){
            //create a socket connection to server
            Socket jack = new Socket("localhost", 1004);
            Client client = new Client(jack, username);

            client.listenMessage(); //start listening in a separate thread

            client.sendMessage(); //start send message
        }
    }
}
