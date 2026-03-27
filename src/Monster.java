/**
 * [Class] Monster extends Entity
 * ตัวแทนศัตรูในเกม — สืบทอดค่าสถานะจาก Entity
 * ใช้ใน: GamePanel.setupRound() — ดู GamePanel.java
 *
 * ศัตรูที่มีในเกม:
 *   enemy1 → ดรอป ARMOR
 *   enemy2 → ดรอป HAT
 *   enemy3 → ดรอป SWORD หรือ BANANA (10%)
 */
public class Monster extends Entity {

    private String imagePath; // path รูปศัตรู เช่น "/images/enemy1.png"
    private PlayerData.Item dropItem; // ไอเทมที่ดรอปเมื่อตาย — ดู PlayerData.java

    public Monster(String imagePath, int hp, int atk, int def, int eva, PlayerData.Item dropItem) {
        super(hp, atk, def, eva); // ส่งค่าสถานะให้ Entity จัดการ
        this.imagePath = imagePath;
        this.dropItem  = dropItem;
    }

    @Override
    public String getImagePath() { return imagePath; }

    public PlayerData.Item getDropItem() { return dropItem; }
}
