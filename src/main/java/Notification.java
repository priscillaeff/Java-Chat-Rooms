import javax.sound.sampled.*;
import java.io.File;
import java.io.IOException;

public class Notification {
    public static void playSound(){
        try{
            File soundFile = new File("notification.wav"); //sound file name
            AudioInputStream audioIn = AudioSystem.getAudioInputStream(soundFile);
            Clip clip = AudioSystem.getClip();
            clip.open(audioIn);
            clip.start();
        } catch(UnsupportedAudioFileException | IOException | LineUnavailableException e){
            e.printStackTrace();
        }
    }
}
