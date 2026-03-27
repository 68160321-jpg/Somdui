import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;

/**
 * [Class] MainFrame extends JFrame
 * หน้าต่างหลักของเกม — ทำหน้าที่ 3 อย่าง:
 *   1. จัดการการเปลี่ยนหน้า (menu / game / character) ด้วย CardLayout
 *   2. รับ keyboard input ทั้งหมดแล้วส่งต่อให้ GamePanel
 *   3. เก็บ PlayerData ที่แชร์ระหว่าง GamePanel และ CharacterPanel
 *
 * ความสัมพันธ์ (Association):
 *   MainFrame → PlayerData (สร้างและเก็บไว้)
 *   MainFrame → GamePanel  (ส่ง PlayerData ให้)
 *   MainFrame → CharacterPanel (ส่ง PlayerData ให้)
 */
public class MainFrame extends JFrame {

    private PlayerData playerData = new PlayerData(); // ข้อมูลผู้เล่น — แชร์กับทุก panel
    private GamePanel gamePanel;
    private CharacterPanel characterPanel;

    // Konami Code ↑↑↓↓←→←→AB — สูตรโกงได้ไอเทมทุกอัน
    private static final int[] KONAMI = {
        KeyEvent.VK_UP, KeyEvent.VK_UP, KeyEvent.VK_DOWN, KeyEvent.VK_DOWN,
        KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT,
        KeyEvent.VK_A, KeyEvent.VK_B
    };
    private int konamiIdx = 0; // ตำแหน่งปัจจุบันใน sequence

    public MainFrame() {
        setTitle("Somdui RPG Game");
        setUndecorated(true); // ไม่มี title bar
        GraphicsEnvironment.getLocalGraphicsEnvironment()
            .getDefaultScreenDevice().setFullScreenWindow(this); // เต็มจอ
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new CardLayout()); // สลับหน้าด้วย CardLayout

        // สร้าง panel ทั้งหมด แล้วเพิ่มเข้า CardLayout
        gamePanel      = new GamePanel(this, playerData);      // หน้าต่อสู้ — ดู GamePanel.java
        characterPanel = new CharacterPanel(this, playerData); // หน้าจัดการไอเทม — ดู CharacterPanel.java
        add(new MainMenuPanel(this), "menu");      // หน้าเมนูหลัก — ดู MainMenuPanel.java
        add(gamePanel,               "game");
        add(characterPanel,          "character");
        showPage("menu"); // เริ่มที่หน้า menu

        // KeyEventDispatcher รับ key ทุกตัวโดยไม่สนว่า focus อยู่ที่ไหน
        KeyboardFocusManager.getCurrentKeyboardFocusManager()
            .addKeyEventDispatcher(e -> {
                if (e.getID() != KeyEvent.KEY_PRESSED) return false;
                int code = e.getKeyCode();

                if (code == KeyEvent.VK_ESCAPE) { System.exit(0); return true; } // ESC = ออกเกม

                // เช็ค Konami Code ทีละตัว
                if (code == KONAMI[konamiIdx]) {
                    if (++konamiIdx >= KONAMI.length) { konamiIdx = 0; activateKonami(); return true; }
                } else {
                    konamiIdx = (code == KONAMI[0]) ? 1 : 0; // reset ถ้ากดผิด
                }

                if (code == KeyEvent.VK_R) { playerData.reset(); gamePanel.startNewRun(); return true; } // R = รีเซ็ต
                if (code == KeyEvent.VK_Z) { playerData.reset(); showPage("menu"); return true; }        // Z = กลับ menu

                // ส่ง key ให้ minigame ที่กำลัง active อยู่ (ตรวจตามลำดับ priority)
                if (gamePanel.isQTEActive()) {
                    // QTE = มินิเกมหลบ กด WASD ตามที่แสดง — ดู GamePanel.startQTE()
                    if (code==KeyEvent.VK_W) gamePanel.onQTEKey('W');
                    else if (code==KeyEvent.VK_A) gamePanel.onQTEKey('A');
                    else if (code==KeyEvent.VK_S) gamePanel.onQTEKey('S');
                    else if (code==KeyEvent.VK_D) gamePanel.onQTEKey('D');
                    return true;
                }
                if (gamePanel.isBlockMGActive()) {
                    // Block MG = วงกลมหด กด W ตอนทับ — ดู GamePanel.startBlockMG()
                    if (code == KeyEvent.VK_W) gamePanel.onBlockMGKey();
                    return true;
                }
                if (gamePanel.isYeahMGActive()) {
                    // AD Mash = กด A D สลับกัน 3 ครั้ง — ดู GamePanel.startYeahMG()
                    if (code==KeyEvent.VK_A) gamePanel.onYeahMGKey('A');
                    else if (code==KeyEvent.VK_D) gamePanel.onYeahMGKey('D');
                    return true;
                }

                // ปุ่มปกติ: Q=โจมตี, W=ป้องกัน, E=หลบ
                if (code == KeyEvent.VK_Q) gamePanel.pressAttack();
                if (code == KeyEvent.VK_W) gamePanel.pressDefend();
                if (code == KeyEvent.VK_E) gamePanel.pressEvade();
                return false;
            });

        setFocusable(true);
        requestFocusInWindow();
        setVisible(true);
    }

    /** Konami Code — ใส่ไอเทมทุกอันเข้า inventory แล้วไปหน้า character */
    private void activateKonami() {
        for (PlayerData.Item item : PlayerData.Item.values())
            playerData.addToInventory(item);
        showPage("character");
    }

    public PlayerData getPlayerData() { return playerData; }

    /**
     * เปลี่ยนหน้า — เรียกจาก panel ต่างๆ เช่น MainMenuPanel, CharacterPanel
     * @param name "menu" | "game" | "character"
     */
    public void showPage(String name) {
        ((CardLayout) getContentPane().getLayout()).show(getContentPane(), name);
        if (name.equals("game"))      gamePanel.startNewRun();   // เริ่ม run ใหม่ทุกครั้งที่เข้าหน้า game
        if (name.equals("character")) characterPanel.refresh();  // โหลดข้อมูลไอเทมใหม่
        switch (name) {
            case "menu":      SoundManager.playLoop("/sounds/menu.wav");      break;
            case "game":      SoundManager.playLoop("/sounds/game.wav");      break;
            case "character": SoundManager.playLoop("/sounds/character.wav"); break;
        }
    }
}
