import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * [Class] GamePanel extends JPanel
 * หน้าต่อสู้หลัก — แสดงตัวละคร, ศัตรู, HP bar, ปุ่ม ATK/DEF/EVA
 *
 * ความสัมพันธ์:
 *   รับ MainFrame เพื่อเรียก showPage() เมื่อจบเกม
 *   รับ PlayerData เพื่ออ่านค่า stat และเพิ่มไอเทม
 *   สร้าง Monster (ดู Monster.java) ทุก round
 *   เรียก BattleSystem (ดู BattleSystem.java) คำนวณดาเมจ
 *
 * ระบบ 5 round:
 *   round 1-4 → สุ่ม enemy1 หรือ enemy2
 *   round 5   → enemy3 (boss)
 *   HP ผู้เล่นคงค่าข้าม round ไม่ heal
 */
public class GamePanel extends JPanel {

    private MainFrame frame;       // ใช้เรียก showPage() — ดู MainFrame.java
    private PlayerData playerData; // ข้อมูลผู้เล่น — ดู PlayerData.java
    private Image background;      // รูป background fgbg.png
    private Image[] roundImgs = new Image[5]; // รูป round1-5.png

    // Component แสดงผล
    private JLabel playerImg, monsterImg;       // รูปตัวละครและศัตรู
    private JProgressBar playerHP, monsterHP;   // HP bar
    private JButton atk, def, eva;              // ปุ่ม Q=โจมตี W=ป้องกัน E=หลบ
    private Rectangle playerFrame = new Rectangle(), monsterFrame = new Rectangle(); // กรอบสีขาว

    // ── สถานะเกม ─────────────────────────────────────────────────────────────
    private int currentRound = 1;          // round ปัจจุบัน (1-5)
    private Monster currentMonster;        // ศัตรูปัจจุบัน — ดู Monster.java
    private int playerHp;                  // HP ผู้เล่น (คงค่าข้าม round)
    private final int playerMaxHp = 200;
    private boolean playerTurn = true;     // true = เทิร์นผู้เล่น, false = เทิร์นศัตรู
    private boolean waitingDefense = false; // true = รอผู้เล่นเลือก block/evade
    private int pendingMonsterDmg = 0;     // ดาเมจที่ศัตรูจะตี (รอผู้เล่นตอบสนอง)
    private JLabel playerActionIcon, monsterActionIcon; // icon action ที่กำลังเด้งอยู่
    private Random rand = new Random();

    // ── QTE (มินิเกมหลบ) ─────────────────────────────────────────────────────
    // กด WASD ตามที่แสดง 6 ตัว ภายใน 5 วิ
    // ถ้าครบ → หลบสำเร็จ (คำนวณดาเมจปกติ) | ผิด/หมดเวลา → ดาเมจ x2
    private static final int QTE_COUNT = 6, QTE_TIME_SEC = 5;
    private static final char[] QTE_KEYS = {'W','A','S','D'};
    private boolean qteActive = false;
    private char[] qteSequence = new char[QTE_COUNT]; // sequence ที่สุ่มไว้
    private int qteIndex, qteTimeLeft;
    private JLabel qteKeyLabel, qteProgressLabel, qteTimerLabel;
    private Timer qteCountdown;

    // ── Block MG (มินิเกมป้องกัน — ยกเว้น enemy3) ───────────────────────────
    // วงกลมใหญ่หดเข้าหาวงเล็ก กด W ตอนทับกัน
    // ถ้าตรง → block ปกติ | ไม่ตรง → รับดาเมจเต็ม
    private static final int BLOCK_MG_SPEED = 700; // ms ที่วงหดจนสุด
    private boolean blockMgActive = false;
    private int blockMgHits = 0;       // กดตรงกี่ครั้ง (ต้องการ 1)
    private long blockMgStart = 0;     // เวลาที่เริ่ม minigame
    private Timer blockMgTimer;        // timer repaint ~60fps

    // ── AD Mash MG (มินิเกมป้องกัน — เฉพาะ enemy3) ──────────────────────────
    // กด A D สลับกัน 3 ครั้ง ภายใน 3 วิ
    // ถ้าครบ → block ปกติ | ไม่ครบ/หมดเวลา → ดาเมจ x2
    private static final int AD_COUNT = 3, AD_TIME_SEC = 3;
    private boolean yeahMgActive = false;
    private int adHits = 0;        // กดถูกกี่ครั้งแล้ว
    private char adNext = 'A';     // ปุ่มที่ต้องกดถัดไป (สลับ A↔D)
    private int adTimeLeft;
    private Timer adCountdown;
    private JLabel adCountLabel, adTimerLabel;

    public GamePanel(MainFrame frame, PlayerData playerData) {
        this.frame = frame;
        this.playerData = playerData;
        setLayout(null);
        for (int i = 0; i < 5; i++)
            roundImgs[i] = loadImage("/images/round" + (i + 1) + ".png");
        background = loadImage("/images/fgbg.png");
        createUI();
    }

    // ── สร้าง UI Component ───────────────────────────────────────────────────

    private void createUI() {
        playerImg = makeCharLabel(); monsterImg = makeCharLabel();
        add(playerImg); add(monsterImg);
        playerHP = makeHPBar(playerMaxHp); monsterHP = makeHPBar(100);
        add(playerHP); add(monsterHP);
        // ปุ่ม 3 ปุ่ม — keyboard shortcut: Q=atk, W=def, E=eva (ดู MainFrame)
        atk = makeBtn("/images/attackbutton.png");
        def = makeBtn("/images/blockbutton.png");
        eva = makeBtn("/images/evadebutton.png");
        add(atk); add(def); add(eva);
        atk.addActionListener(e -> onAttack());
        def.addActionListener(e -> onDefend());
        eva.addActionListener(e -> onEvade());

        // hint ปุ่มมุมซ้ายล่าง
        JLabel hint = new JLabel(
            "<html><div style='color:white;background:rgba(0,0,0,0.5);padding:8px;line-height:1.8'>" +
            "<b style='color:#FFD700'>Controls</b><br>" +
            "Q = Attack<br>" +
            "W = Block<br>" +
            "E = Dodge<br>" +
            "<span style='color:#aaa;font-size:10px'>Block → Hit W when the ring fits<br>" +
            "Dodge → Type the keys shown<br>" +
            "Boss block → Press A D x3 in time</span>" +
            "</div></html>"
        );
        hint.setVerticalAlignment(SwingConstants.BOTTOM);
        add(hint);
        addComponentListener(new java.awt.event.ComponentAdapter() {
            public void componentResized(java.awt.event.ComponentEvent e) {
                hint.setBounds(10, getHeight() - 185, 280, 175);
                relayout();
            }
        });
    }

    private JLabel makeCharLabel() {
        JLabel l = new JLabel();
        l.setHorizontalAlignment(SwingConstants.CENTER);
        l.setVerticalAlignment(SwingConstants.CENTER);
        return l;
    }

    private JProgressBar makeHPBar(int max) {
        JProgressBar b = new JProgressBar(0, max);
        b.setStringPainted(true); // แสดงตัวเลข "hp / max"
        b.setFont(new Font("Arial", Font.BOLD, 12));
        return b;
    }

    private JButton makeBtn(String path) {
        JButton btn = new JButton(loadIcon(path, 250, 70));
        btn.setBorderPainted(false); btn.setContentAreaFilled(false); btn.setFocusPainted(false);
        // สร้าง icon จางสำหรับตอน disabled (Overloading ของ AlphaComposite)
        if (btn.getIcon() instanceof ImageIcon) {
            Image src = ((ImageIcon) btn.getIcon()).getImage();
            BufferedImage buf = new BufferedImage(250, 70, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = buf.createGraphics();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
            g2.drawImage(src, 0, 0, 250, 70, null); g2.dispose();
            btn.setDisabledIcon(new ImageIcon(buf));
        }
        return btn;
    }

    // ── จัดตำแหน่ง Component ─────────────────────────────────────────────────

    private void relayout() {
        int w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) return;
        int fW = (int)(w*0.28), fH = (int)(h*0.60), fY = (int)(h*0.18);
        int cx = w/2, gap = (int)(w*0.04);
        int pX = cx - gap - fW, mX = cx + gap; // ผู้เล่นซ้าย, ศัตรูขวา
        playerFrame.setBounds(pX, fY, fW, fH);
        monsterFrame.setBounds(mX, fY, fW, fH);
        int pad = 8;
        // โหลดรูปตัวละครตาม equipped — getCharacterSet() ดู PlayerData.java
        playerImg.setIcon(loadIcon(playerData.getCharacterSet(), fW-pad*2, fH-pad*2));
        monsterImg.setIcon(loadIcon(currentMonster != null ? currentMonster.getImagePath() : "/images/enemy1.png", fW-pad*2, fH-pad*2));
        playerImg.setBounds(pX+pad, fY+pad, fW-pad*2, fH-pad*2);
        monsterImg.setBounds(mX+pad, fY+pad, fW-pad*2, fH-pad*2);
        int hpY = fY + fH + 8;
        playerHP.setBounds(pX, hpY, fW, 14); monsterHP.setBounds(mX, hpY, fW, 14);
        int bW=250, bH=70, bGap=20, bX=(w-(bW*3+bGap*2))/2, bY=h-bH-(int)(h*0.06);
        atk.setBounds(bX, bY, bW, bH);
        def.setBounds(bX+bW+bGap, bY, bW, bH);
        eva.setBounds(bX+(bW+bGap)*2, bY, bW, bH);
        repaint();
    }

    // ── วาดหน้าจอ (Override จาก JPanel) ─────────────────────────────────────

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        if (background != null) g2.drawImage(background, 0, 0, w, h, this);
        drawFrame(g2, playerFrame); drawFrame(g2, monsterFrame); // กรอบสีขาว
        // รูป round กลางบน
        if (currentRound > 0 && playerFrame.width > 0) {
            Image ri = roundImgs[currentRound-1];
            if (ri != null) g2.drawImage(ri, (w-220)/2, playerFrame.y-72-40, 220, 72, this);
        }
        // stat panel ข้างกรอบ — ซ้าย=ผู้เล่น, ขวา=ศัตรู
        if (playerFrame.width > 0) {
            int sGap = 20, sW = 130;
            drawStats(g2, playerFrame.x-sGap-sW, playerFrame.y, playerFrame.height,
                playerData.getAtk(), playerData.getDef(), playerData.getEva());
            drawStats(g2, monsterFrame.x+monsterFrame.width+sGap, monsterFrame.y, monsterFrame.height,
                currentMonster!=null?currentMonster.getAtk():0,
                currentMonster!=null?currentMonster.getDef():0,
                currentMonster!=null?currentMonster.getEva():0);
        }
        drawBlockMG(g2); // วาด Block MG ทับบนทุกอย่าง (ถ้า active)
    }

    private void drawFrame(Graphics2D g2, Rectangle r) {
        if (r.width == 0) return;
        g2.setColor(new Color(0,0,0,40)); g2.fillRoundRect(r.x+4,r.y+4,r.width,r.height,16,16); // เงา
        g2.setColor(Color.WHITE); g2.fillRoundRect(r.x,r.y,r.width,r.height,16,16);              // พื้นขาว
        g2.setColor(new Color(90,60,30)); g2.setStroke(new BasicStroke(4));
        g2.drawRoundRect(r.x,r.y,r.width,r.height,16,16); g2.setStroke(new BasicStroke(1));      // ขอบน้ำตาล
    }

    private void drawStats(Graphics2D g2, int x, int fy, int fh, int a, int d, int e) {
        String[] lbl = {"ATK","DEF","EVA"}; int[] val = {a,d,e};
        String[] ico = {"/images/attack.png","/images/defend.png","/images/evade.png"};
        Color[] col = {new Color(220,60,60),new Color(100,180,255),new Color(60,200,100)};
        int rowH=52, iconS=40, pW=130, sy=fy+(fh-rowH*3)/2;
        for (int i=0; i<3; i++) {
            int iy = sy+i*rowH;
            g2.setColor(new Color(0,0,0,65)); g2.fillRoundRect(x,iy+2,pW,rowH-4,12,12);
            Image ic = loadImage(ico[i]);
            if (ic!=null) g2.drawImage(ic,x+6,iy+(rowH-iconS)/2,iconS,iconS,this);
            g2.setFont(new Font("Arial",Font.BOLD,13)); g2.setColor(new Color(210,210,210));
            g2.drawString(lbl[i],x+iconS+12,iy+rowH/2-3);
            g2.setFont(new Font("Arial",Font.BOLD,20)); g2.setColor(col[i]);
            g2.drawString(String.valueOf(val[i]),x+iconS+12,iy+rowH/2+16);
        }
    }

    // ── Game Flow ─────────────────────────────────────────────────────────────

    /** เรียกจาก MainFrame.showPage("game") — เริ่ม run ใหม่ทั้งหมด */
    public void startNewRun() { currentRound=1; playerHp=playerMaxHp; setupRound(); }

    /** ตั้งค่าศัตรูและ reset state สำหรับ round ปัจจุบัน */
    private void setupRound() {
        if (currentRound == 5) {
            // round 5 = boss enemy3, 10% โอกาสดรอป BANANA แทน SWORD
            PlayerData.Item drop = rand.nextInt(10)==0 ? PlayerData.Item.BANANA : PlayerData.Item.SWORD;
            currentMonster = new Monster("/images/enemy3.png", 150, 20, 12, 8, drop);
        } else if (rand.nextBoolean()) {
            currentMonster = new Monster("/images/enemy1.png", 80, 12, 5, 6, PlayerData.Item.ARMOR);
        } else {
            currentMonster = new Monster("/images/enemy2.png", 100, 15, 8, 10, PlayerData.Item.HAT);
        }
        playerTurn=true; waitingDefense=false; pendingMonsterDmg=0;
        refreshHP(playerHP, playerHp, playerMaxHp);
        refreshHP(monsterHP, currentMonster.getHp(), currentMonster.getMaxHp());
        setMode(true); relayout();
    }

    // ── Battle Logic ──────────────────────────────────────────────────────────

    /** ผู้เล่นกดโจมตี — AI ศัตรูสุ่ม block/evade แล้วคำนวณดาเมจ */
    private void onAttack() {
        if (!playerTurn || waitingDefense) return;
        showIcon(playerImg, "/images/attack.png", true);
        String ai = BattleSystem.aiChooseDefense(); // AI เลือก block หรือ evade
        showIcon(monsterImg, ai.equals("block") ? "/images/defend.png" : "/images/evade.png", false);
        int dmg = BattleSystem.resolveDefense(playerData.getAtk(), ai, currentMonster.getDef(), currentMonster.getEva());
        currentMonster.takeDamage(dmg); // หักเลือดศัตรู — takeDamage() มาจาก Entity/Damageable
        floatText(monsterImg, dmg==0?"MISS":"-"+dmg, dmg==0?Color.YELLOW:Color.RED);
        animateHP(monsterHP, currentMonster.getHp(), currentMonster.getMaxHp());
        playerTurn=false; atk.setEnabled(false); def.setEnabled(false); eva.setEnabled(false);
        if (currentMonster.getHp()<=0) checkEnd(); else delay(800, this::startEnemyTurn);
    }

    /** เริ่มเทิร์นศัตรู — เปิดปุ่ม DEF/EVA ให้ผู้เล่นเลือก */
    private void startEnemyTurn() {
        pendingMonsterDmg=currentMonster.getAtk(); // เก็บดาเมจไว้รอผู้เล่นตอบสนอง
        waitingDefense=true;
        atk.setEnabled(false); def.setEnabled(true); eva.setEnabled(true);
        floatText(monsterImg, "ATTACK!", Color.ORANGE);
    }

    /** ผู้เล่นกดป้องกัน — enemy3 ใช้ AD Mash, อื่นๆ ใช้ Block MG */
    private void onDefend() {
        if (!waitingDefense) return;
        showIcon(playerImg, "/images/defend.png", true);
        waitingDefense=false; atk.setEnabled(false); def.setEnabled(false); eva.setEnabled(false);
        if (currentMonster!=null && currentMonster.getImagePath().contains("enemy3"))
            startYeahMG(); // enemy3 → AD Mash MG
        else
            startBlockMG(); // อื่นๆ → Block MG
    }

    /** ผู้เล่นกดหลบ — ทุก enemy ใช้ QTE */
    private void onEvade() {
        if (!waitingDefense) return;
        showIcon(playerImg, "/images/evade.png", true);
        waitingDefense=false; atk.setEnabled(false); def.setEnabled(false); eva.setEnabled(false);
        startQTE();
    }

    /** หักเลือดผู้เล่น แล้วเช็คว่าจบเกมไหม */
    private void applyPlayerDmg(int dmg) {
        playerHp = Math.max(playerHp-dmg, 0);
        floatText(playerImg, dmg==0?"MISS":"-"+dmg, dmg==0?Color.YELLOW:Color.RED);
        animateHP(playerHP, playerHp, playerMaxHp);
        playerTurn=true; checkEnd();
        if (playerHp>0) setMode(true); // กลับมาเปิดปุ่ม ATK
    }

    /** เช็คว่าใครตาย — แพ้=กลับ menu, ชนะ=ขึ้น round ถัดไป */
    private void checkEnd() {
        if (playerHp<=0) {
            // แพ้ — reset inventory แล้วกลับ menu
            delay(1000, () -> { playerData.reset(); frame.showPage("menu"); });
        } else if (currentMonster.getHp()<=0) {
            // ชนะ round — drop ไอเทม
            boolean isNew = playerData.addToInventory(currentMonster.getDropItem());
            if (isNew) showDrop(getDropImg(currentMonster.getDropItem()));
            int wait = isNew ? 1800 : 1000;
            if (currentRound>=5) delay(wait, () -> frame.showPage("menu")); // ชนะทั้งหมด
            else { currentRound++; delay(wait, this::setupRound); }         // ขึ้น round ถัดไป
        }
    }

    // ── QTE (มินิเกมหลบ) ─────────────────────────────────────────────────────

    /** เริ่ม QTE — สุ่ม sequence 6 ตัวจาก WASD แล้วแสดงตัวแรก */
    private void startQTE() {
        qteActive=true; qteIndex=0; qteTimeLeft=QTE_TIME_SEC;
        for (int i=0; i<QTE_COUNT; i++) qteSequence[i]=QTE_KEYS[rand.nextInt(4)];
        qteCountdown = new Timer(1000, null);
        qteCountdown.addActionListener(e -> {
            if (--qteTimeLeft<=0) { qteCountdown.stop(); endQTE(false); } // หมดเวลา = ผิด
            else updateQTETimer();
        });
        qteCountdown.start();
        showQTEKey();
    }

    /** แสดงตัวอักษรปัจจุบันพร้อม animation เด้งขึ้น */
    private void showQTEKey() {
        if (qteKeyLabel!=null) { remove(qteKeyLabel); qteKeyLabel=null; }
        if (qteProgressLabel!=null) { remove(qteProgressLabel); qteProgressLabel=null; }
        if (qteTimerLabel==null) { // สร้าง timer label ครั้งแรกเท่านั้น
            qteTimerLabel = makeOverlayLabel(qteTimeLeft+"s", 32, Color.ORANGE);
            qteTimerLabel.setBounds(getWidth()/2-40, getHeight()/2-170, 80, 40);
            add(qteTimerLabel); setComponentZOrder(qteTimerLabel, 0);
        }
        int w=getWidth(), h=getHeight(), sz=140, cx=w/2-sz/2, sy=h/2-sz/2+40;
        qteKeyLabel = new JLabel(String.valueOf(qteSequence[qteIndex]), SwingConstants.CENTER);
        qteKeyLabel.setFont(new Font("Arial",Font.BOLD,100)); qteKeyLabel.setForeground(Color.YELLOW);
        qteKeyLabel.setOpaque(true); qteKeyLabel.setBackground(new Color(0,0,0,180));
        qteKeyLabel.setBorder(BorderFactory.createLineBorder(Color.YELLOW,4));
        qteKeyLabel.setBounds(cx, sy, sz, sz);
        add(qteKeyLabel); setComponentZOrder(qteKeyLabel, 0);
        qteProgressLabel = makeOverlayLabel((qteIndex+1)+" / "+QTE_COUNT, 22, Color.WHITE);
        qteProgressLabel.setBounds(w/2-60, sy-36, 120, 30);
        add(qteProgressLabel); setComponentZOrder(qteProgressLabel, 0);
        // animation เด้งขึ้น 40px
        Timer t = new Timer(18, null);
        t.addActionListener(e -> {
            if (qteKeyLabel==null){t.stop();return;}
            qteKeyLabel.setLocation(qteKeyLabel.getX(), qteKeyLabel.getY()-2);
            if (qteProgressLabel!=null) qteProgressLabel.setLocation(qteProgressLabel.getX(), qteProgressLabel.getY()-2);
            repaint(); if (qteKeyLabel.getY()<sy-40) t.stop();
        });
        t.start(); repaint();
    }

    private void updateQTETimer() {
        if (qteTimerLabel==null) return;
        qteTimerLabel.setText(qteTimeLeft+"s");
        qteTimerLabel.setForeground(qteTimeLeft<=2?Color.RED:Color.ORANGE); repaint();
    }

    /** รับ key จาก MainFrame — ถ้าถูกไปตัวถัดไป, ผิดจบทันที */
    public void onQTEKey(char key) {
        if (!qteActive) return;
        if (Character.toUpperCase(key)==qteSequence[qteIndex]) {
            if (++qteIndex>=QTE_COUNT) { qteCountdown.stop(); endQTE(true); } // ครบ = สำเร็จ
            else delay(150, this::showQTEKey);
        } else { qteCountdown.stop(); endQTE(false); } // ผิด = ล้มเหลว
    }

    private void endQTE(boolean ok) {
        qteActive=false;
        if (qteCountdown!=null){qteCountdown.stop();qteCountdown=null;}
        removeLabel(qteKeyLabel); qteKeyLabel=null;
        removeLabel(qteProgressLabel); qteProgressLabel=null;
        removeLabel(qteTimerLabel); qteTimerLabel=null;
        repaint();
        if (ok) // สำเร็จ → คำนวณดาเมจปกติ
            applyPlayerDmg(BattleSystem.resolveDefense(pendingMonsterDmg,"evade",playerData.getDef(),playerData.getEva()));
        else { // ล้มเหลว → ดาเมจ x2
            floatText(playerImg, qteTimeLeft<=0?"TIME OUT!":"MISS QTE!", Color.RED);
            delay(400,()->applyPlayerDmg(pendingMonsterDmg*2));
        }
    }

    public boolean isQTEActive() { return qteActive; }

    // ── Block MG (วงกลมหด) ───────────────────────────────────────────────────

    /** เริ่ม Block MG — วงใหญ่หดเข้าหาวงเล็กใน BLOCK_MG_SPEED ms */
    private void startBlockMG() {
        blockMgActive=true; blockMgHits=0; blockMgStart=System.currentTimeMillis();
        // timer repaint ~60fps + เช็คว่าหมดเวลาหรือยัง
        blockMgTimer = new Timer(16, e -> { repaint(); if (System.currentTimeMillis()-blockMgStart>=BLOCK_MG_SPEED) endBlockMG(); });
        blockMgTimer.start();
    }

    /** วาดวงกลม — เรียกจาก paintComponent() */
    private void drawBlockMG(Graphics2D g2) {
        if (!blockMgActive) return;
        int w=getWidth(), h=getHeight(), cx=w/2, cy=h/2, tR=45, maxR=180;
        long el = Math.min(System.currentTimeMillis()-blockMgStart, BLOCK_MG_SPEED);
        int sR = (int)(maxR-(maxR-tR)*(el/(double)BLOCK_MG_SPEED)); // รัศมีวงใหญ่ที่หดลง
        // วงเล็ก target (ฟ้า)
        g2.setColor(new Color(100,180,255,60)); g2.fillOval(cx-tR,cy-tR,tR*2,tR*2);
        g2.setColor(new Color(100,180,255)); g2.setStroke(new BasicStroke(4));
        g2.drawOval(cx-tR,cy-tR,tR*2,tR*2);
        g2.setFont(new Font("Arial",Font.BOLD,40)); g2.setColor(Color.WHITE);
        FontMetrics fm=g2.getFontMetrics();
        g2.drawString("W",cx-fm.stringWidth("W")/2,cy+fm.getAscent()/2-4);
        // วงใหญ่หดเข้า — เหลืองเมื่อใกล้ target (zone)
        boolean near = Math.abs(sR-tR)<20;
        g2.setColor(near?Color.YELLOW:new Color(220,220,220,210)); g2.setStroke(new BasicStroke(6));
        g2.drawOval(cx-sR,cy-sR,sR*2,sR*2); g2.setStroke(new BasicStroke(1));
    }

    /** รับ key W จาก MainFrame — เช็คว่าวงอยู่ใน zone หรือเปล่า */
    public void onBlockMGKey() {
        if (!blockMgActive) return;
        long el=Math.min(System.currentTimeMillis()-blockMgStart,BLOCK_MG_SPEED);
        int sR=(int)(180-(180-45)*(el/(double)BLOCK_MG_SPEED));
        if (Math.abs(sR-45)<20) { blockMgHits++; floatTextCenter("NICE!",new Color(0,220,80)); }
        else floatTextCenter("MISS!",Color.RED);
        endBlockMG();
    }

    private void endBlockMG() {
        if (!blockMgActive) return;
        blockMgActive=false;
        if (blockMgTimer!=null){blockMgTimer.stop();blockMgTimer=null;}
        repaint();
        if (blockMgHits>=1) // กดตรง → block ปกติ
            applyPlayerDmg(BattleSystem.resolveDefense(pendingMonsterDmg,"block",playerData.getDef(),playerData.getEva()));
        else // กดผิด → รับดาเมจเต็ม
            applyPlayerDmg(pendingMonsterDmg);
    }

    public boolean isBlockMGActive() { return blockMgActive; }

    // ── AD Mash MG (กด A D สลับ — เฉพาะ enemy3) ─────────────────────────────

    /** เริ่ม AD Mash — แสดงตัวอักษรที่ต้องกด พร้อม countdown */
    private void startYeahMG() {
        yeahMgActive=true; adHits=0; adNext='A'; adTimeLeft=AD_TIME_SEC;
        int w=getWidth(), h=getHeight(), cy=h/2;
        // label แสดงปุ่มที่ต้องกดถัดไป (A หรือ D)
        adCountLabel = new JLabel("A", SwingConstants.CENTER);
        adCountLabel.setFont(new Font("Arial",Font.BOLD,80)); adCountLabel.setForeground(new Color(80,220,255));
        adCountLabel.setOpaque(true); adCountLabel.setBackground(new Color(0,0,0,180));
        adCountLabel.setBorder(BorderFactory.createLineBorder(new Color(80,220,255),3));
        adCountLabel.setBounds(w/2-80,cy-60,160,120);
        add(adCountLabel); setComponentZOrder(adCountLabel,0);
        adTimerLabel = makeOverlayLabel(adTimeLeft+"s",28,Color.ORANGE);
        adTimerLabel.setBounds(w/2-40,cy+75,80,36);
        add(adTimerLabel); setComponentZOrder(adTimerLabel,0);
        adCountdown = new Timer(1000, null);
        adCountdown.addActionListener(e -> {
            if (--adTimeLeft<=0){adCountdown.stop();endYeahMG(false);} // หมดเวลา = ล้มเหลว
            else { adTimerLabel.setText(adTimeLeft+"s"); adTimerLabel.setForeground(adTimeLeft<=2?Color.RED:Color.ORANGE); repaint(); }
        });
        adCountdown.start(); repaint();
    }

    /** รับ key A/D จาก MainFrame — ถ้าถูกลำดับนับ, ผิดลำดับ reset */
    public void onYeahMGKey(char key) {
        if (!yeahMgActive) return;
        char u=Character.toUpperCase(key);
        if (u!='A'&&u!='D') return;
        if (u==adNext) {
            adNext=(adNext=='A')?'D':'A'; // สลับ A↔D
            if (adCountLabel!=null) adCountLabel.setText(++adHits>=AD_COUNT?"✓":String.valueOf(adNext));
            repaint();
            if (adHits>=AD_COUNT){adCountdown.stop();endYeahMG(true);} // ครบ 3 = สำเร็จ
        } else {
            adHits=0; adNext='A'; // กดผิดลำดับ → reset
            if(adCountLabel!=null)adCountLabel.setText("A"); repaint();
        }
    }

    private void endYeahMG(boolean ok) {
        yeahMgActive=false;
        if (adCountdown!=null){adCountdown.stop();adCountdown=null;}
        removeLabel(adCountLabel); adCountLabel=null;
        removeLabel(adTimerLabel); adTimerLabel=null;
        repaint();
        if (ok) // สำเร็จ → block ปกติ
            applyPlayerDmg(BattleSystem.resolveDefense(pendingMonsterDmg,"block",playerData.getDef(),playerData.getEva()));
        else // ล้มเหลว → ดาเมจ x2
            applyPlayerDmg(pendingMonsterDmg*2);
    }

    public boolean isYeahMGActive() { return yeahMgActive; }

    // ── Helper Methods ────────────────────────────────────────────────────────

    /** เรียกจาก MainFrame เมื่อกด Q/W/E */
    public void pressAttack(){atk.doClick();} public void pressDefend(){def.doClick();} public void pressEvade(){eva.doClick();}

    /** true = เปิด ATK ปิด DEF/EVA | false = ปิดทั้งหมด */
    private void setMode(boolean attackMode) { atk.setEnabled(attackMode); def.setEnabled(!attackMode); eva.setEnabled(!attackMode); }

    private void refreshHP(JProgressBar bar, int hp, int max) {
        bar.setMaximum(max); bar.setValue(hp); bar.setString(hp+" / "+max); updateHPColor(bar,hp,max);
    }

    private void updateHPColor(JProgressBar bar, int hp, int max) {
        double r=(double)hp/max; bar.setForeground(r>0.6?Color.GREEN:r>0.3?Color.YELLOW:Color.RED);
    }

    private void animateHP(JProgressBar bar, int target, int max) {
        Timer t=new Timer(15,null);
        t.addActionListener(e->{
            int cur=bar.getValue(); if(cur==target){t.stop();return;}
            bar.setValue(cur>target?cur-1:cur+1); bar.setString(bar.getValue()+" / "+max);
            updateHPColor(bar,bar.getValue(),max);
        }); t.start();
    }

    /** แสดง icon action เด้งขึ้นเหนือตัวละคร (ลบอันเก่าก่อน) */
    private void showIcon(JLabel target, String path, boolean isPlayer) {
        JLabel old=isPlayer?playerActionIcon:monsterActionIcon;
        if(old!=null) remove(old);
        ImageIcon icon=loadIcon(path,160,160); if(icon==null) return;
        JLabel lbl=new JLabel(icon);
        int x=target.getX()+target.getWidth()/2-80, y=target.getY()+target.getHeight()/2-80;
        lbl.setBounds(x,y,160,160); add(lbl); setComponentZOrder(lbl,0); repaint();
        if(isPlayer) playerActionIcon=lbl; else monsterActionIcon=lbl;
        Timer t=new Timer(30,null);
        t.addActionListener(e->{
            lbl.setLocation(lbl.getX(),lbl.getY()-3);
            if(lbl.getY()<y-120){remove(lbl);if(lbl==playerActionIcon)playerActionIcon=null;if(lbl==monsterActionIcon)monsterActionIcon=null;repaint();t.stop();}
        }); t.start();
    }

    /** ตัวเลขดาเมจเด้งขึ้นเหนือ target */
    private void floatText(JLabel target, String text, Color color) {
        JLabel lbl=new JLabel(text); lbl.setForeground(color); lbl.setFont(new Font("Arial",Font.BOLD,22));
        int x=target.getX()+target.getWidth()/2-40, y=target.getY()+40;
        lbl.setBounds(x,y,120,30); add(lbl); setComponentZOrder(lbl,0); repaint();
        Timer t=new Timer(30,null);
        t.addActionListener(e->{lbl.setLocation(lbl.getX(),lbl.getY()-2);if(lbl.getY()<y-80){remove(lbl);repaint();t.stop();}});
        t.start();
    }

    /** ข้อความเด้งขึ้นกลางจอ — ใช้กับ Block MG (NICE!/MISS!) */
    private void floatTextCenter(String text, Color color) {
        int w=getWidth(),h=getHeight(),sy=h/2+30;
        JLabel lbl=new JLabel(text,SwingConstants.CENTER); lbl.setForeground(color); lbl.setFont(new Font("Arial",Font.BOLD,22));
        lbl.setBounds(w/2-60,sy,120,30); add(lbl); setComponentZOrder(lbl,0); repaint();
        Timer t=new Timer(30,null);
        t.addActionListener(e->{lbl.setLocation(lbl.getX(),lbl.getY()-3);if(lbl.getY()<sy-100){remove(lbl);repaint();t.stop();}});
        t.start();
    }

    /** animation ไอเทม drop เด้งขึ้นกลางจอ */
    private void showDrop(String path) {
        if(path==null) return;
        ImageIcon icon=loadIcon(path,120,120); if(icon==null) return;
        int w=getWidth(),h=getHeight(),sy=h/2;
        JLabel lbl=new JLabel(icon); lbl.setBounds((w-120)/2,sy,120,120);
        add(lbl); setComponentZOrder(lbl,0); repaint();
        Timer t=new Timer(20,null);
        t.addActionListener(e->{lbl.setLocation(lbl.getX(),lbl.getY()-2);if(lbl.getY()<sy-150){remove(lbl);repaint();t.stop();}});
        t.start();
    }

    /** คืน path รูป icon ไอเทม — ใช้ใน showDrop() */
    private String getDropImg(PlayerData.Item item) {
        switch(item){
            case HAT:    return "/images/bearUi.png";
            case ARMOR:  return "/images/necktaiUi.png";
            case SWORD:  return "/images/swordUi.png";
            case BANANA: return "/images/bananaU.png";
        }
        return null;
    }

    /** สร้าง label พื้นหลังดำโปร่งใส — ใช้กับ QTE timer, AD timer */
    private JLabel makeOverlayLabel(String text, int size, Color color) {
        JLabel l=new JLabel(text,SwingConstants.CENTER); l.setFont(new Font("Arial",Font.BOLD,size));
        l.setForeground(color); l.setOpaque(true); l.setBackground(new Color(0,0,0,160)); return l;
    }

    private void removeLabel(JLabel l) { if(l!=null) remove(l); }

    /** หน่วงเวลา ms แล้วรัน action — ใช้แทน Thread.sleep() */
    private void delay(int ms, Runnable r) { Timer t=new Timer(ms,e->r.run()); t.setRepeats(false); t.start(); }

    private Image loadImage(String path) {
        try{return new ImageIcon(getClass().getResource(path)).getImage();}catch(Exception e){return null;}
    }

    private ImageIcon loadIcon(String path, int w, int h) {
        try{Image img=new ImageIcon(getClass().getResource(path)).getImage();return new ImageIcon(img.getScaledInstance(w,h,Image.SCALE_SMOOTH));}catch(Exception e){return null;}
    }
}
