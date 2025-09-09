import java.util.*;

public class MessageData {
    private String message;
    private Set<Receiver> receivers;
    private String senderID;

    //constructor to initialize MessageData object with message, receiver, and sender
    public MessageData(String message, Set<Receiver> receivers, String senderID) {
        this.message = message;
        this.receivers = new HashSet<>(receivers);
        this.senderID = senderID;
    }

    public String getMessage() {
        return message;
    }

    public Set<Receiver> getReceivers() {
        return new LinkedHashSet<>(receivers);
    }

    public String getSenderID() {
        return senderID;
    }

    //overriding to compare MessageData objects based on message, receiver, and sender
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MessageData that = (MessageData) o;
        return Objects.equals(message, that.message) &&
                Objects.equals(receivers, that.receivers) &&
                Objects.equals(senderID, that.senderID);
    }

    //overriding to generate hash code based on message, receiver, and sender
    @Override
    public int hashCode() {
        return Objects.hash(message, receivers, senderID);
    }
}
