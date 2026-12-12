package com.jdebardi.wankit;

import java.util.regex.*;

final class Direct {
    static final int BASE=672,END=700;
    static boolean modem(String report,String name){
        if(name==null||!name.matches("[a-zA-Z0-9_.-]{1,16}"))return false;
        for(String line:report.split("\n"))if(line.startsWith(name+"   Quectel USB modem"))return true;
        return false;
    }
    static int frame(String result){
        Matcher tech=Pattern.compile("AT OK • ([234])G").matcher(result);
        int row=tech.find()?Integer.parseInt(tech.group(1))-1:0;
        Matcher csq=Pattern.compile("CSQ ([0-9]{1,2})/31").matcher(result);
        int q=csq.find()?Integer.parseInt(csq.group(1)):-1;
        int level=q<0||q>31?6:q==0?0:q<=6?1:q<=12?2:q<=18?3:q<=24?4:5;
        return BASE+row*7+level;
    }
}
