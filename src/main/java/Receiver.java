import java.util.Objects;

public class Receiver {
    private final String username;
    private final String id;

    //constructor to initialize receiver object with name and id
    public Receiver(String username, String id) {
        this.username = username;
        this.id = id;
    }
    public String getUsername() {
        return username;
    }
    public String getId() {
        return id;
    }

    //overriding to return formatted string representation of object
    @Override
    public String toString(){
        return username + "#" + id;
    }

    //overriding to compare object based on id
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Receiver receiver = (Receiver) obj;
        return id.equals(receiver.id);
    }

    //overriding to generate hash code based on id and username
    @Override
    public int hashCode() {
        return Objects.hash(id, username);
    }
}