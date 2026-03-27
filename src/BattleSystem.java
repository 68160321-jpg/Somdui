import java.util.Random;

/**
 * [Class] BattleSystem
 * คำนวณดาเมจและ AI ศัตรู — ใช้ใน GamePanel.onAttack/onDefend/onEvade
 *
 * สูตรคำนวณ:
 *   block: def >= dmg → รับ 1 | def < dmg → รับ (dmg - def)
 *   evade: สุ่ม 50/50 ก่อน
 *          ถ้าผ่าน → evade >= dmg → รับ 0 | evade < dmg → รับเต็ม
 *          ถ้าไม่ผ่าน → รับเต็ม
 */
public class BattleSystem {

    private static final Random rand = new Random();

    /**
     * คำนวณดาเมจที่รับจริงหลังป้องกัน
     * เรียกจาก: GamePanel.onAttack(), endQTE(), endBlockMG(), endYeahMG()
     *
     * @param dmg    ดาเมจก่อนป้องกัน
     * @param action "block" หรือ "evade"
     * @param def    ค่าป้องกันของผู้รับ
     * @param evade  ค่าหลบหลีกของผู้รับ
     */
    public static int resolveDefense(int dmg, String action, int def, int evade) {
        if (action.equals("block")) {
            return def >= dmg ? 1 : dmg - def; // ป้องกันได้ → รับ 1, ไม่พอ → รับส่วนที่เหลือ
        }
        if (action.equals("evade")) {
            // สุ่ม 50/50 ก่อน ถ้าผ่านค่อยเช็ค evade stat
            return rand.nextBoolean() ? (evade >= dmg ? 0 : dmg) : dmg;
        }
        return dmg; // ไม่ได้ป้องกัน → รับเต็ม
    }

    /**
     * AI ศัตรูสุ่มเลือกว่าจะ block หรือ evade
     * เรียกจาก: GamePanel.onAttack()
     */
    public static String aiChooseDefense() {
        return rand.nextBoolean() ? "block" : "evade";
    }
}
