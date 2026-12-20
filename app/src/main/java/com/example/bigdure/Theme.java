package com.example.bigdure;

/** Tema visual idêntico aos sete temas do script original. */
public final class Theme {
    public final String key;
    public final String name;
    public final String title;
    public final String subtitle;
    public final String stopText;
    public final String resumeText;
    public final int primary;
    public final int accent;
    public final int bg;
    public final int card;
    public final int hdr;
    public final int success;

    public Theme(String key, String name, String title, String subtitle,
                 String stopText, String resumeText,
                 int primary, int accent, int bg, int card, int hdr, int success) {
        this.key = key;
        this.name = name;
        this.title = title;
        this.subtitle = subtitle;
        this.stopText = stopText;
        this.resumeText = resumeText;
        this.primary = primary;
        this.accent = accent;
        this.bg = bg;
        this.card = card;
        this.hdr = hdr;
        this.success = success;
    }

    public static final Theme[] ALL = {
        new Theme("dio", "DIO • THE WORLD", "DIO", "— T H E   W O R L D —",
                "ZA WARUDO! (parar o tempo)", "TOKI WA UGOKIDASU (voltar)",
                0xFFFFD400, 0xFFB46CFF, 0xFF0B0B0F, 0xFF14141C, 0xFF3A1263, 0xFF00D27A),
        new Theme("jotaro", "JOTARO • STAR PLATINUM", "JOTARO", "— S T A R   P L A T I N U M —",
                "STAR PLATINUM: THE WORLD!", "TOKI WA UGOKIDASU (voltar)",
                0xFF8F7BFF, 0xFF7FB2FF, 0xFF07080F, 0xFF0F1220, 0xFF14206B, 0xFF00D27A),
        new Theme("diego", "DIEGO • THE WORLD", "DIEGO", "— T H E   W O R L D —",
                "THE WORLD! (parar o tempo)", "TOKI WA UGOKIDASU (voltar)",
                0xFF38E8C6, 0xFFFFE066, 0xFF06100E, 0xFF0E1B18, 0xFF0D4A40, 0xFF00D27A),
        new Theme("heaven", "THE WORLD OVER HEAVEN", "DIO", "— O V E R   H E A V E N —",
                "THE WORLD OVER HEAVEN!", "TOKI WA UGOKIDASU (voltar)",
                0xFFF5F0DC, 0xFFFFE9A6, 0xFF0C0A08, 0xFF171310, 0xFF5A4310, 0xFF00D27A),
        new Theme("crimson", "DIAVOLO • KING CRIMSON", "DIAVOLO", "— K I N G   C R I M S O N —",
                "KING CRIMSON! (apagar o tempo)", "O TEMPO VOLTA (voltar)",
                0xFFFF4D6D, 0xFFFF8FA8, 0xFF0F0508, 0xFF1A0A0F, 0xFF5A0A22, 0xFF00D27A),
        new Theme("gyro", "GYRO ZEPPELI • STEEL BALL RUN", "GYRO", "GOLDEN SPIN • STEEL BALL RUN",
                "GOLDEN SPIN • ATIVAR", "RELEASE THE SPIN • VOLTAR",
                0xFFE6D45F, 0xFFA8EF54, 0xFF080F08, 0xFF121E12, 0xFF1D3B1D, 0xFF91DC42),
        new Theme("made_in_heaven", "ENRICO PUCCI • MADE IN HEAVEN", "PUCCI", "M A D E   I N   H E A V E N",
                "MADE IN HEAVEN • ACELERAR", "TIME ACCELERATED • RETORNAR",
                0xFFD9F3FF, 0xFFB9EAFF, 0xFF080C16, 0xFF101B2B, 0xFF263B5D, 0xFF8DE7FF),
    };

    public static int indexOf(String key) {
        for (int i = 0; i < ALL.length; i++) {
            if (ALL[i].key.equals(key)) return i;
        }
        return 1;
    }
}
