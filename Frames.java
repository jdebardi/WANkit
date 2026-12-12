package com.oceanlink.wanprobe;

final class Frames {
    static final String SOCKET="com.oceanlink.wanprobe.icons.v6";
    static final String[] titles={"Clear","Test • EE only","Test • EE + SIM 1 / 5G",
        "Test • VF + SIM 2 / 4G","Test • Ethernet 2","Test • Wi-Fi R",
        "Router API verified","Router check unsuccessful","Router check pending"};
    static final int[] signal={0,0,R.drawable.sample1,R.drawable.sample2,R.drawable.eth,
        R.drawable.wifi,R.drawable.connected,R.drawable.unavailable,R.drawable.pending};
    static final int[] spn={0,R.drawable.operator1,R.drawable.operator1,R.drawable.operator2,0,0,0,0,0};
    static boolean valid(int i){return i>=0&&i<titles.length;}
}
