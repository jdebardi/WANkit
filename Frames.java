package com.jdebardi.wankit;

final class Frames {
    static final String SOCKET="com.jdebardi.wankit.icons.v8";
    static final String[] baseTitles={"Clear","Test • EE only","Test • EE + SIM 1 / 5G",
        "Test • VF + SIM 2 / 4G","Test • Ethernet 2","Test • Wi-Fi R",
        "Router API verified","Router check unsuccessful","Router check pending"};
    static final int[] baseSignal={0,0,R.drawable.sample1,R.drawable.sample2,R.drawable.eth,
        R.drawable.wifi,R.drawable.connected,R.drawable.unavailable,R.drawable.pending};
    static final int[] baseSpn={0,R.drawable.operator1,R.drawable.operator1,R.drawable.operator2,0,0,0,0,0};
    static final String[] titles=java.util.Arrays.copyOf(baseTitles,542);
    static final int[] signal=java.util.Arrays.copyOf(baseSignal,542);
    static final int[] spn=java.util.Arrays.copyOf(baseSpn,542);
    static {
        for(int i=534;i<=538;i++){
            titles[i]="Wi-Fi repeater";
            signal[i]=new int[]{R.drawable.wr0,R.drawable.wr1,R.drawable.wr2,R.drawable.wr3,R.drawable.wr4}[i-534];
        }
        titles[539]="Ethernet 1";signal[539]=R.drawable.eth1;
        titles[540]="Multiple WANs";signal[540]=R.drawable.multi;
        titles[541]="Ethernet 2";signal[541]=R.drawable.eth;
        int[] operators={0,R.drawable.operator1,R.drawable.operator2,R.drawable.op_o2,R.drawable.op_three};
        for(int i=9;i<534;i++){
            titles[i]="Cellular IPv4";
            signal[i]=RadioIds.ids[(i-9)/5];
            spn[i]=operators[(i-9)%5];
        }
    }
    static boolean valid(int i){return i>=0&&i<titles.length;}
}
