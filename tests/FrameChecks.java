package com.oceanlink.wanprobe;
public class FrameChecks {
    public static void main(String[] args){
        for(int i=-1;i<=255;i++){
            if(Frames.valid(i)!=(i>=0&&i<=8))throw new AssertionError(i);
            if(!Frames.valid(i))continue;
            if((Frames.spn[i]!=0)!=(i>=1&&i<=3))throw new AssertionError(i);
            if((Frames.signal[i]!=0)!=(i>=2))throw new AssertionError(i);
        }
        if(Frames.signal[2]==Frames.signal[3] || Frames.spn[2]==Frames.spn[3])
            throw new AssertionError("SIM profiles must be distinct");
        System.out.println("Icon mapping and command bounds passed");
    }
}
