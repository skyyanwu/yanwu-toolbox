/*
 * 作者：sky言午
 */

package com.example.networktoggler;

/**
 * 按键表：把用户可选的按键名映射为 USB HID Keyboard/Keypad usage id。
 * <p>
 * vkbd 守护进程（libvkbd.so）按 usage id 注入，因此任意键都能注入，
 * 不再像旧版那样把 Shift / Enter / Q / 数字键写死。
 */
public final class KeyTable {

    public static final int MOD_CTRL = 1;
    public static final int MOD_SHIFT = 2;
    public static final int MOD_ALT = 4;
    public static final int MOD_GUI = 8;

    /** 一个可选按键：键盘键给 usage，鼠标键给 mouseBtn */
    public static final class Key {
        public final String name;
        public final int usage;
        public final int mouseBtn;

        Key(String name, int usage, int mouseBtn) {
            this.name = name;
            this.usage = usage;
            this.mouseBtn = mouseBtn;
        }

        public boolean isMouse() {
            return mouseBtn > 0;
        }
    }

    public static final String[] CATEGORIES = {
            "字母 A–Z",
            "数字 0–9",
            "功能键 F1–F12",
            "编辑键 / 方向键",
            "符号",
            "鼠标按键"
    };

    private static Key kb(String name, int usage) {
        return new Key(name, usage, 0);
    }

    private static Key mouse(String name, int btn) {
        return new Key(name, 0, btn);
    }

    private static final Key[] LETTERS = new Key[26];
    private static final Key[] DIGITS = new Key[10];
    private static final Key[] FUNCTION_KEYS = new Key[12];

    private static final Key[] EDIT_KEYS = {
            kb("Enter", 0x28),
            kb("Esc", 0x29),
            kb("Backspace", 0x2A),
            kb("Tab", 0x2B),
            kb("空格", 0x2C),
            kb("Insert", 0x49),
            kb("Home", 0x4A),
            kb("PgUp", 0x4B),
            kb("Delete", 0x4C),
            kb("End", 0x4D),
            kb("PgDn", 0x4E),
            kb("→ 右方向", 0x4F),
            kb("← 左方向", 0x50),
            kb("↓ 下方向", 0x51),
            kb("↑ 上方向", 0x52)
    };

    private static final Key[] SYMBOLS = {
            kb("-", 0x2D),
            kb("=", 0x2E),
            kb("[", 0x2F),
            kb("]", 0x30),
            kb("\\", 0x31),
            kb(";", 0x33),
            kb("'", 0x34),
            kb("`", 0x35),
            kb(",", 0x36),
            kb(".", 0x37),
            kb("/", 0x38)
    };

    private static final Key[] MOUSE_KEYS = {
            mouse("鼠标左键", 1),
            mouse("鼠标右键", 2),
            mouse("鼠标中键", 4)
    };

    static {
        for (int i = 0; i < 26; i++) {
            LETTERS[i] = kb(String.valueOf((char) ('A' + i)), 0x04 + i);
        }
        for (int i = 0; i < 9; i++) {
            DIGITS[i] = kb(String.valueOf(i + 1), 0x1E + i);
        }
        DIGITS[9] = kb("0", 0x27);
        for (int i = 0; i < 12; i++) {
            FUNCTION_KEYS[i] = kb("F" + (i + 1), 0x3A + i);
        }
    }

    private KeyTable() {
    }

    /** 「只用修饰键」：不按任何主键，只按下 Ctrl / Shift / Alt / Win（如单独的 Shift） */
    public static Key onlyMods() {
        return new Key("", 0, 0);
    }

    /** 返回某个分类下的全部按键 */
    public static Key[] keysOfCategory(int category) {
        switch (category) {
            case 0:
                return LETTERS;
            case 1:
                return DIGITS;
            case 2:
                return FUNCTION_KEYS;
            case 3:
                return EDIT_KEYS;
            case 4:
                return SYMBOLS;
            case 5:
                return MOUSE_KEYS;
            default:
                return LETTERS;
        }
    }

    /** 按显示名反查按键；找不到返回 null */
    public static Key find(String name) {
        if (name == null) return null;
        for (int c = 0; c < CATEGORIES.length; c++) {
            Key[] list = keysOfCategory(c);
            for (int i = 0; i < list.length; i++) {
                if (list[i].name.equals(name)) return list[i];
            }
        }
        return null;
    }

    /** 修饰键名称 */
    public static String modName(int bit) {
        switch (bit) {
            case MOD_CTRL:
                return "Ctrl";
            case MOD_SHIFT:
                return "Shift";
            case MOD_ALT:
                return "Alt";
            case MOD_GUI:
                return "Win";
            default:
                return "";
        }
    }
}
