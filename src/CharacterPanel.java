import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * หน้าจัดการไอเทม
 * ซ้าย: รูปตัวละคร | กลาง: slot HEAD/BODY/WEAPON | ขวา: inventory 2x3
 */
public class CharacterPanel extends JPanel {

    private MainFrame frame;
    private PlayerData playerData;
    private Image background;

    private JLabel characterImg;
    private JButton slotHead, slotBody, slotWeapon;
    private JButton[] invSlots = new JButton[6];
    private JButton returnBtn;
    private PlayerData.Item[] invItems = new PlayerData.Item[6];

    public CharacterPanel(MainFrame frame, PlayerData playerData) {
        this.frame = frame;
        this.playerData = playerData;
        setLayout(null);
        background = loadImage("/images/fgbg.png");
        createUI();
    }

    private void createUI() {
        characterImg = new JLabel();
        characterImg.setHorizontalAlignment(SwingConstants.CENTER);
        characterImg.setVerticalAlignment(SwingConstants.CENTER);
        add(characterImg);

        slotHead   = makeBtn("/images/headUi.png",   110, 110);
        slotBody   = makeBtn("/images/bodyUi.png",   110, 110);
        slotWeapon = makeBtn("/images/weaponUi.png", 110, 110);
        slotHead.addActionListener(e   -> toggle(PlayerData.Item.HAT));
        slotBody.addActionListener(e   -> toggleBody());
        slotWeapon.addActionListener(e -> toggle(PlayerData.Item.SWORD));
        add(slotHead); add(slotBody); add(slotWeapon);

        for (int i = 0; i < 6; i++) {
            final int idx = i;
            invSlots[i] = makeBtn(null, 100, 100);
            invSlots[i].addActionListener(e -> onInvClick(idx));
            add(invSlots[i]);
        }

        returnBtn = makeBtn("/images/return.png", 160, 55);
        returnBtn.addActionListener(e -> frame.showPage("menu"));
        add(returnBtn);

        addComponentListener(new java.awt.event.ComponentAdapter() {
            public void componentResized(java.awt.event.ComponentEvent e) { relayout(); }
        });
    }

    public void refresh() {
        updateCharImg(); updateSlots(); updateInventory(); repaint();
    }

    // ── Update UI ────────────────────────────────────────────────────────────

    private void updateCharImg() {
        int w = getWidth(), h = getHeight();
        if (w == 0) return;
        characterImg.setIcon(loadIcon(playerData.getCharacterSet(), (int)(w*0.28), (int)(h*0.72)));
    }

    private void updateSlots() {
        // slot body แสดง BANANA ถ้าใส่ BANANA ไม่งั้นแสดง ARMOR
        if (playerData.isEquipped(PlayerData.Item.BANANA))
            updateSlot(slotBody, PlayerData.Item.BANANA, "/images/bananaU.png",    "/images/bodyUi.png");
        else
            updateSlot(slotBody, PlayerData.Item.ARMOR,  "/images/necktaiUi.png",  "/images/bodyUi.png");

        updateSlot(slotHead,   PlayerData.Item.HAT,   "/images/bearUi.png",  "/images/headUi.png");
        updateSlot(slotWeapon, PlayerData.Item.SWORD, "/images/swordUi.png", "/images/weaponUi.png");

        // ใส่ BANANA → ล็อค HEAD และ WEAPON
        boolean banana = playerData.isEquipped(PlayerData.Item.BANANA);
        slotHead.setEnabled(!banana);
        slotWeapon.setEnabled(!banana);
    }

    private void updateSlot(JButton btn, PlayerData.Item item, String onImg, String offImg) {
        int s = (int)(getHeight() * 0.17);
        boolean on = playerData.isEquipped(item);
        btn.setIcon(loadIcon(on ? onImg : offImg, s, s));
        btn.setOpaque(on);
        btn.setBackground(on ? new Color(180, 140, 80) : null);
    }

    private void updateInventory() {
        List<PlayerData.Item> items = new ArrayList<>(playerData.getInventory());
        for (int i = 0; i < 6; i++) {
            if (i < items.size()) {
                invItems[i] = items.get(i);
                invSlots[i].setIcon(loadIcon(itemImg(invItems[i]), 100, 100));
            } else {
                invItems[i] = null;
                invSlots[i].setIcon(null);
            }
        }
    }

    // ── Actions ──────────────────────────────────────────────────────────────

    private void onInvClick(int idx) {
        PlayerData.Item item = invItems[idx];
        if (item == null) return;
        if (item == PlayerData.Item.ARMOR || item == PlayerData.Item.BANANA) toggleBody(item);
        else toggle(item);
    }

    private void toggle(PlayerData.Item item) {
        if (!playerData.hasInInventory(item)) return;
        if (playerData.isEquipped(item)) playerData.unequip(item);
        else playerData.equip(item);
        refresh();
    }

    // กดที่ slot body → ถอดอันที่ใส่อยู่
    private void toggleBody() {
        if (playerData.isEquipped(PlayerData.Item.BANANA)) playerData.unequip(PlayerData.Item.BANANA);
        else if (playerData.isEquipped(PlayerData.Item.ARMOR)) playerData.unequip(PlayerData.Item.ARMOR);
        refresh();
    }

    // กดที่ inventory → ใส่/ถอด
    private void toggleBody(PlayerData.Item item) {
        if (playerData.isEquipped(item)) playerData.unequip(item);
        else playerData.equip(item);
        refresh();
    }

    // ── Layout ───────────────────────────────────────────────────────────────

    private void relayout() {
        int w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) return;

        int cH = (int)(h*0.82), topY = (h-cH)/2;

        // ซ้าย: ตัวละคร
        int charW=(int)(w*0.28), charH=(int)(cH*0.88), charX=(int)(w*0.04);
        int charY = topY + (cH-charH)/2;
        characterImg.setBounds(charX, charY, charW, charH);
        returnBtn.setBounds(charX, charY+charH+12, 160, 55);

        // กลาง: 3 slot
        int sS=(int)(h*0.17), sGap=(int)(h*0.03), sX=(int)(w*0.40);
        int sY = topY + (cH - sS*3 - sGap*2) / 2;
        slotHead.setBounds(sX, sY, sS, sS);
        slotBody.setBounds(sX, sY+sS+sGap, sS, sS);
        slotWeapon.setBounds(sX, sY+(sS+sGap)*2, sS, sS);

        // ขวา: inventory 2x3
        int invX = sX+sS+(int)(w*0.04), invW = (int)(w*0.96)-invX;
        int cGap=12, cW=(invW-cGap*3)/2, cHH=(cH-cGap*4)/3;
        for (int i = 0; i < 6; i++)
            invSlots[i].setBounds(invX+cGap+(i%2)*(cW+cGap), topY+cGap+(i/2)*(cHH+cGap), cW, cHH);

        updateCharImg(); updateSlots(); repaint();
    }

    // ── Paint ────────────────────────────────────────────────────────────────

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (background != null) g2.drawImage(background, 0, 0, getWidth(), getHeight(), this);

        if (characterImg.getWidth() > 0) {
            Rectangle r = characterImg.getBounds();
            drawFrame(g2, r.x-8, r.y-8, r.width+16, r.height+16);
        }
        if (invSlots[0].getWidth() > 0) {
            Rectangle a=invSlots[0].getBounds(), z=invSlots[5].getBounds();
            drawFrame(g2, a.x-12, a.y-12, z.x+z.width-a.x+24, z.y+z.height-a.y+24);
        }
    }

    private void drawFrame(Graphics2D g2, int x, int y, int w, int h) {
        g2.setColor(new Color(0,0,0,40));      g2.fillRoundRect(x+4,y+4,w,h,16,16);
        g2.setColor(new Color(200,170,120));   g2.fillRoundRect(x,y,w,h,16,16);
        g2.setColor(new Color(90,60,30));      g2.setStroke(new BasicStroke(4));
        g2.drawRoundRect(x,y,w,h,16,16);      g2.setStroke(new BasicStroke(1));
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private JButton makeBtn(String path, int w, int h) {
        JButton btn = new JButton();
        if (path != null) btn.setIcon(loadIcon(path, w, h));
        btn.setBorderPainted(false); btn.setContentAreaFilled(false); btn.setFocusPainted(false);
        return btn;
    }

    private String itemImg(PlayerData.Item item) {
        switch (item) {
            case HAT:    return "/images/bearUi.png";
            case ARMOR:  return "/images/necktaiUi.png";
            case SWORD:  return "/images/swordUi.png";
            case BANANA: return "/images/bananaU.png";
        }
        return null;
    }

    private Image loadImage(String path) {
        try { return new ImageIcon(getClass().getResource(path)).getImage(); }
        catch (Exception e) { return null; }
    }

    private ImageIcon loadIcon(String path, int w, int h) {
        try { return new ImageIcon(new ImageIcon(getClass().getResource(path)).getImage().getScaledInstance(w, h, Image.SCALE_SMOOTH)); }
        catch (Exception e) { return null; }
    }
}
