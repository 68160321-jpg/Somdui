/**
 * [Interface] Damageable
 * กำหนดว่า object ที่รับดาเมจได้ต้องมี method อะไรบ้าง
 * ใช้กับ: Monster (ผ่าน Entity) — ดู Entity.java
 */
public interface Damageable {
    void takeDamage(int dmg); // หักเลือดตามดาเมจที่รับ
    int getHp();              // คืนค่า HP ปัจจุบัน
}
