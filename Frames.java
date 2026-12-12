package com.jdebardi.wankit;

final class Frames {
    static final String SOCKET="com.jdebardi.wankit.icons.v9";
    static final String[] baseTitles={"Clear","Test • EE only","Test • EE + SIM 1 / 5G",
        "Test • VF + SIM 2 / 4G","Test • Ethernet 2","Test • Wi-Fi R",
        "Router API verified","Router check unsuccessful","Router check pending"};
    static final int[] baseSignal={0,0,R.drawable.sample1,R.drawable.sample2,R.drawable.eth,
        R.drawable.wifi,R.drawable.connected,R.drawable.unavailable,R.drawable.pending};
    static final int[] baseSpn={0,R.drawable.operator1,R.drawable.operator1,R.drawable.operator2,0,0,0,0,0};
    static final String[] titles=java.util.Arrays.copyOf(baseTitles,Direct.END);
    static final int[] signal=java.util.Arrays.copyOf(baseSignal,Direct.END);
    static final int[] spn=java.util.Arrays.copyOf(baseSpn,Direct.END);
    static {
        for(int i=534;i<=538;i++){
            titles[i]="Wi-Fi repeater";
            signal[i]=new int[]{R.drawable.wr0,R.drawable.wr1,R.drawable.wr2,R.drawable.wr3,R.drawable.wr4}[i-534];
        }
        titles[539]="Ethernet 1";signal[539]=R.drawable.eth1;
        titles[540]="Multiple WANs";signal[540]=R.drawable.multi;
        titles[541]="Ethernet 2";signal[541]=R.drawable.eth;
        for(int i=542;i<672;i++){
            titles[i]="Wi-Fi "+(char)('A'+(i-542)/5);
            signal[i]=Markers.ids[i-542];
        }
        for(int i=Direct.BASE;i<Direct.END;i++){
            int row=(i-Direct.BASE)/7,level=(i-Direct.BASE)%7;
            titles[i]="USB modem • M • "+(row==0?"Network unknown":(row+1)+"G")+" • "+(level==6?"Signal unknown":level+"/5 bars");
            signal[i]=UsbIcons.ids[i-Direct.BASE];
        }
        int[] operators={0,R.drawable.operator1,R.drawable.operator2,R.drawable.op_o2,R.drawable.op_three};
        for(int i=9;i<534;i++){
            titles[i]=((i-9)/5)%7==6?"Cellular • signal unavailable":"Cellular IPv4";
            signal[i]=RadioIds.ids[(i-9)/5];
            spn[i]=operators[(i-9)%5];
        }
    }
    static int family(int i){
        if(i>=Direct.BASE)return 1;
        if(i>=9&&i<534)return 2;
        if(i>=542||i>=534&&i<=538)return 3;
        return 10+i;
    }
    static int style(int frame,boolean spnOn,boolean simOn,String marker){
        if(frame>=9&&frame<534){
            int code=frame-9;
            if(!simOn)code%=175;
            if(!spnOn)code-=code%5;
            return 9+code;
        }
        if(frame>=534&&frame<=538&&marker.matches("[A-Z]")&&!marker.equals("R"))
            return 542+(marker.charAt(0)-'A')*5+frame-534;
        return frame;
    }
    static boolean valid(int i){return i>=0&&i<titles.length;}
}
