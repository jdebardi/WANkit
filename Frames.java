package com.oceanlink.wanprobe;

final class Frames {
    static final String SOCKET="com.oceanlink.wanprobe.icons.v8";
    static final String[] baseTitles={"Clear","Test • EE only","Test • EE + SIM 1 / 5G",
        "Test • VF + SIM 2 / 4G","Test • Ethernet 2","Test • Wi-Fi R",
        "Router API verified","Router check unsuccessful","Router check pending"};
    static final int[] baseSignal={0,0,R.drawable.sample1,R.drawable.sample2,R.drawable.eth,
        R.drawable.wifi,R.drawable.connected,R.drawable.unavailable,R.drawable.pending};
    static final int[] baseSpn={0,R.drawable.operator1,R.drawable.operator1,R.drawable.operator2,0,0,0,0,0};
    static final String[] titles=java.util.Arrays.copyOf(baseTitles,534);
    static final int[] signal=java.util.Arrays.copyOf(baseSignal,534);
    static final int[] spn=java.util.Arrays.copyOf(baseSpn,534);
    static {
        int[] operators={0,R.drawable.operator1,R.drawable.operator2,R.drawable.op_o2,R.drawable.op_three};
        for(int i=9;i<titles.length;i++){
            titles[i]="Router modem • WAN selection unconfirmed";
            signal[i]=RadioIds.ids[(i-9)/5];
            spn[i]=operators[(i-9)%5];
        }
    }
    static boolean valid(int i){return i>=0&&i<titles.length;}
}
