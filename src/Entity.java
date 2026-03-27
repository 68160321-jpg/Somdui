/**
 * [Abstract Class] Entity
 * คลาสต้นแบบของทุก entity ในเกม — สร้าง object ตรงๆ ไม่ได้
 * ต้อง extend แล้ว implement getImagePath() เอง
 *
 * implement: Damageable (ดู Damageable.java)
 * คลาสลูก: Monster (ดู Monster.java)
 */
public abstract class Entity implements Damageable {

    // ค่าสถานะพื้นฐานที่ทุก entity มี
    protected int hp, maxHp, atk, def, eva;

    public Entity(int hp, int atk, int def, int eva) {
        this.maxHp = this.hp = hp;
        this.atk = atk;
        this.def = def;
        this.eva = eva;
    }

    // implement จาก Damageable — หักเลือด ไม่ต่ำกว่า 0
    @Override
    public void takeDamage(int dmg) { hp = Math.max(hp - dmg, 0); }

    @Override
    public int getHp()    { return hp; }
    public int getMaxHp() { return maxHp; }
    public int getAtk()   { return atk; }
    public int getDef()   { return def; }
    public int getEva()   { return eva; }
    public boolean isAlive() { return hp > 0; }

    // คลาสลูกต้อง implement — บอกว่ารูปของตัวเองอยู่ที่ไหน
    public abstract String getImagePath();
}
