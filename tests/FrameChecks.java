package com.jdebardi.wankit;
public class FrameChecks {
    public static void main(String[] args){
        for(int i=-1;i<=701;i++){
            if(Frames.valid(i)!=(i>=0&&i<Direct.END))throw new AssertionError(i);
            if(!Frames.valid(i))continue;
            int high=65+i/26,low=65+i%26;
            if(high>91||low>90||(high-65)*26+low-65!=i)throw new AssertionError(i);
            if(i>=Direct.BASE&&Frames.style(i,false,false,"R")!=i)throw new AssertionError(i);
            if((Frames.spn[i]!=0)!=((i>=1&&i<=3)||(i>=9&&i<534&&(i-9)%5!=0)))throw new AssertionError(i);
            if((Frames.signal[i]!=0)!=(i>=2))throw new AssertionError(i);
        }
        if(Frames.signal[2]==Frames.signal[3] || Frames.spn[2]==Frames.spn[3])
            throw new AssertionError("SIM profiles must be distinct");
        for(int f=9;f<534;f++){
            if(Frames.style(f,true,true,"R")!=f)throw new AssertionError();
            int hidden=Frames.style(f,false,false,"R");
            if(Frames.spn[hidden]!=0||hidden>=184)throw new AssertionError();
        }
        for(char c='A';c<='Z';c++)for(int f=534;f<=538;f++)
            if(!Frames.valid(Frames.style(f,true,true,String.valueOf(c))))throw new AssertionError();
        System.out.println("Icon mapping and command bounds passed");
    }
}
