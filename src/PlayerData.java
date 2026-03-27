import java.util.HashSet;
import java.util.Set;

/**
 * [Class] PlayerData
 * เก็บข้อมูลผู้เล่นทั้งหมด — ส่งต่อระหว่าง GamePanel และ CharacterPanel ผ่าน MainFrame
 *
 * ความสัมพันธ์:
 *   MainFrame สร้าง PlayerData แล้วส่งให้ GamePanel และ CharacterPanel (Association)
 *   GamePanel ใช้อ่านค่า stat และ addToInventory() เมื่อฆ่าศัตรู
 *   CharacterPanel ใช้ equip/unequip และแสดงผล inventory
 */
public class PlayerData {

    // ไอเทมทั้งหมดในเกม
    public enum Item { HAT, ARMOR, SWORD, BANANA }

    // ค่าสถานะพื้นฐาน (ก่อนใส่ไอเทม)
    public static final int BASE_ATK = 20;
    public static final int BASE_DEF = 10;
    public static final int BASE_EVA = 20;
    public static final int BASE_HP  = 200;

    // bonus เมื่อใส่ไอเทม
    public static final int HAT_EVA_BONUS   = 10; // EVA: 20 → 30
    public static final int ARMOR_DEF_BONUS = 10; // DEF: 10 → 20
    public static final int SWORD_ATK_BONUS = 10; // ATK: 20 → 30
    public static final int BANANA_BONUS    = 25; // ทุกค่า +25 แต่ล็อค HAT และ SWORD

    private Set<Item> inventory = new HashSet<>(); // ไอเทมที่ได้จาก drop
    private Set<Item> equipped  = new HashSet<>(); // ไอเทมที่ใส่อยู่ตอนนี้

    // ── Inventory ────────────────────────────────────────────────────────────

    /** เพิ่มไอเทมเข้า inventory — คืน true ถ้าเพิ่มสำเร็จ (ไม่ซ้ำ) */
    public boolean addToInventory(Item item) { return inventory.add(item); }
    public boolean hasInInventory(Item item) { return inventory.contains(item); }
    public Set<Item> getInventory() { return inventory; }

    // ── Equip ────────────────────────────────────────────────────────────────

    /**
     * ใส่ไอเทม — มีกฎพิเศษสำหรับ BANANA:
     *   ใส่ BANANA → ถอด HAT และ SWORD ออกอัตโนมัติ
     *   ใส่ HAT/SWORD → ทำไม่ได้ถ้า BANANA equipped อยู่
     */
    public void equip(Item item) {
        if (!inventory.contains(item)) return;
        if (item == Item.BANANA) {
            equipped.remove(Item.HAT);   // BANANA ล็อค HAT
            equipped.remove(Item.SWORD); // BANANA ล็อค SWORD
            equipped.add(Item.BANANA);
        } else if (item == Item.HAT || item == Item.SWORD) {
            if (!equipped.contains(Item.BANANA)) equipped.add(item); // ใส่ได้เฉพาะตอนไม่มี BANANA
        } else {
            equipped.add(item); // ARMOR ใส่ได้ปกติ
        }
    }

    public void unequip(Item item)          { equipped.remove(item); }
    public boolean isEquipped(Item item)    { return equipped.contains(item); }
    public Set<Item> getEquipped()          { return equipped; }

    // ── Stats ────────────────────────────────────────────────────────────────

    // ค่าสถานะรวม base + bonus จากไอเทมที่ใส่อยู่
    public int getAtk() {
        int b = equipped.contains(Item.BANANA) ? BANANA_BONUS : 0;
        return BASE_ATK + (equipped.contains(Item.SWORD) ? SWORD_ATK_BONUS : 0) + b;
    }
    public int getDef() {
        int b = equipped.contains(Item.BANANA) ? BANANA_BONUS : 0;
        return BASE_DEF + (equipped.contains(Item.ARMOR) ? ARMOR_DEF_BONUS : 0) + b;
    }
    public int getEva() {
        int b = equipped.contains(Item.BANANA) ? BANANA_BONUS : 0;
        return BASE_EVA + (equipped.contains(Item.HAT) ? HAT_EVA_BONUS : 0) + b;
    }

    /**
     * คืน path รูปตัวละครตามไอเทมที่ใส่อยู่
     * ใช้ใน: GamePanel.relayout() และ CharacterPanel.updateCharImg()
     *
     * set1=หมวก, set2=ชุด, set3=ดาบ, set4=หมวก+ชุด
     * set5=หมวก+ดาบ, set6=ชุด+ดาบ, set7=ครบ 3 ชิ้น
     * Banana.png=ใส่ชุดกล้วย
     */
    public String getCharacterSet() {
        if (equipped.contains(Item.BANANA)) return "/images/Banana.png";
        boolean h = equipped.contains(Item.HAT);
        boolean a = equipped.contains(Item.ARMOR);
        boolean s = equipped.contains(Item.SWORD);
        if (h && a && s) return "/images/set7.png";
        if (h && a)      return "/images/set4.png";
        if (h && s)      return "/images/set5.png";
        if (a && s)      return "/images/set6.png";
        if (h)           return "/images/set1.png";
        if (a)           return "/images/set2.png";
        if (s)           return "/images/set3.png";
        return "/images/cardcharacter.png"; // ไม่ใส่อะไรเลย
    }

    /** reset ทุกอย่าง — เรียกเมื่อแพ้ หรือกด Z กลับ menu */
    public void reset() {
        inventory.clear();
        equipped.clear();
    }
}
