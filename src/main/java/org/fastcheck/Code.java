package org.fastcheck;


public class Code {
    public static final String SINK_COLOR = "\"red\""; //红色
    public static final String SRC_COLOR = "\"blue\""; //蓝色
    public static final String TEST_COLOR = "\"orange\""; //橘色
    public static final String STAT_COLOR = "\"#A52A2A\""; //棕色
    public static final String LINE_COLOR = "\"#666666\""; //行号颜色
    public static final int INITIAL = 0;
    public static final int STAT = 1;
    public static final int TEST = 2;
    public static final int SRC = 3;
    public static final int SINK = 4;
    final static String[] colors = new String[5];
    final static boolean[] bold = new boolean[5];

    static {
        colors[STAT] = STAT_COLOR;
        colors[TEST] = TEST_COLOR;
        colors[SRC] = SRC_COLOR;
        colors[SINK] = SINK_COLOR;

        bold[INITIAL] = false;
        bold[STAT] = false;
        bold[TEST] = true;
        bold[SRC] = true;
        bold[SINK] = true;
    }



    private final int line;
    private final String code;
    private int level;
    private Boolean isDefault;

    public Code(int l, String c) {
        line = l;
        code = c;
        level = INITIAL;
        isDefault = null;
    }

    public int getLine(){
        return line;
    }

    public void setLevel(int l, Boolean d){
        if(l > level)
            level = l;
        isDefault = d;
    }

    public int getLevel() {
        return level;
    }

    public String format(){
        StringBuilder sb = new StringBuilder(code.replace("%s", "%%s"));
        if(level != INITIAL){
            sb.insert(0, "<font color=" + colors[level] + ">");
            sb.append("</font>");
            if(bold[level]){
                sb.insert(0, "<b>");
                sb.append("</b>");
            }
//            char c = (isDefault == null) ?' ' : (isDefault ? '+' : '-');
//            return String.format("<div style='background-color:%s;'><b> %3d:%c</b> %s</div>",
//                    "#f0f0f0", line, c, sb);
            return String.format("<div style='background-color:%s;'><b> %3d: </b>  %s</div>",
                    "#f0f0f0", line, sb);
        } else {
            return String.format("<font color=%s> %3d: </font>  %s\n",
                    Code.LINE_COLOR, line, sb);
        }
    }
}
