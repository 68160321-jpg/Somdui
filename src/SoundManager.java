import javax.sound.sampled.*;
import java.net.URL;

public class SoundManager {

    private static Clip clip;
    private static boolean isMuted = false;
    private static String currentTrack = "";

    // 🔊 เล่นเพลง loop
    public static void playLoop(String path) {
        try {
            // 🔥 ถ้าเพลงเดิม ไม่ต้องเล่นซ้ำ
            if (path.equals(currentTrack)) return;

            currentTrack = path;

            // 🔥 หยุดเพลงเก่า
            if (clip != null && clip.isRunning()) {
                clip.stop();
                clip.close();
            }

            URL url = SoundManager.class.getResource(path);
            if (url == null) {
                System.out.println("Sound not found: " + path);
                return;
            }

            AudioInputStream audio = AudioSystem.getAudioInputStream(url);

            clip = AudioSystem.getClip();
            clip.open(audio);

            // คุมเสียง
            FloatControl volume = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);

            if (isMuted) {
                volume.setValue(-80.0f); // mute
            } else {
                volume.setValue(-18.0f); // ปกติ
            }

            clip.loop(Clip.LOOP_CONTINUOUSLY);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // เปิด/ปิดเสียง
    public static void toggleMute() {
        if (clip == null) return;

        isMuted = !isMuted;

        FloatControl volume = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);

        if (isMuted) {
            volume.setValue(-80.0f);
        } else {
            volume.setValue(-15.0f);
        }
    }

    // เช็คสถานะ
    public static boolean isMuted() {
        return isMuted;
    }

    // หยุดเสียง
    public static void stop() {
        if (clip != null) {
            clip.stop();
            clip.close();
        }
    }
}