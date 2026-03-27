import javax.swing.*;
import java.awt.*;
import java.net.URL;

public class MainMenuPanel extends JPanel {

    private Image background;

    private JButton startBtn;
    private JButton charBtn;
    private JButton exitBtn;

    private JButton soundBtn;
    private ImageIcon soundOn;
    private ImageIcon soundOff;

    public MainMenuPanel(MainFrame frame){

        setLayout(null);

        loadBackground();
        createMainButtons(frame);
        createSoundButton();
        setupResponsiveLayout();
    }

    private void loadBackground() {
        URL url = getClass().getResource("/images/Background.png");

        if (url != null) {
            background = new ImageIcon(url).getImage();
        } else {
            System.out.println("Background not found!");
        }
    }

    private void createMainButtons(MainFrame frame) {

        startBtn = createButton("/images/Start.png", e -> frame.showPage("game"));
        charBtn = createButton("/images/Character.png", e -> frame.showPage("character"));
        exitBtn = createButton("/images/Exit.png", e -> System.exit(0));

        add(startBtn);
        add(charBtn);
        add(exitBtn);
    }

    private void createSoundButton() {

        soundOn = new ImageIcon(getClass().getResource("/images/openS.png"));
        soundOff = new ImageIcon(getClass().getResource("/images/closeS.png"));

        soundBtn = new JButton(soundOn);

        soundBtn.setBorderPainted(false);
        soundBtn.setContentAreaFilled(false);
        soundBtn.setFocusPainted(false);

        soundBtn.addActionListener(e -> {
            SoundManager.toggleMute();
            soundBtn.setIcon(SoundManager.isMuted() ? soundOff : soundOn);
        });

        add(soundBtn);
    }

    private void setupResponsiveLayout() {

        int btnWidth = 250;
        int btnHeight = 70;
        int gap = 15;

        addComponentListener(new java.awt.event.ComponentAdapter() {
            public void componentResized(java.awt.event.ComponentEvent evt) {

                int w = getWidth();
                int h = getHeight();

                // ปุ่มเมนู (ขวาล่าง)
                int x = w - btnWidth - 100;
                int y = h - (btnHeight * 3 + gap * 2) - 50;

                startBtn.setBounds(x, y, btnWidth, btnHeight);
                charBtn.setBounds(x, y + btnHeight + gap, btnWidth, btnHeight);
                exitBtn.setBounds(x, y + (btnHeight + gap) * 2, btnWidth, btnHeight);

                // ปุ่มเสียง (ซ้ายบน)
                soundBtn.setBounds(30, 30, 75, 75);
            }
        });
    }

    private JButton createButton(String path, java.awt.event.ActionListener action) {

        ImageIcon icon = new ImageIcon(getClass().getResource(path));
        JButton btn = new JButton(icon);

        btn.setOpaque(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);

        btn.addActionListener(action);

        return btn;
    }

    @Override
    protected void paintComponent(Graphics g){
        super.paintComponent(g);

        if(background != null){
            g.drawImage(background, 0, 0, getWidth(), getHeight(), this);
        }
    }
}