package com.jdebardi.wankit;
import java.util.*;

final class RouterPath {
    static final class Link {
        final String id, gateway;
        final boolean ethernet;
        final List<String> prefixes=new ArrayList<>();
        Link(String id,String gateway,boolean ethernet){
            this.id=id;this.gateway=gateway;this.ethernet=ethernet;
        }
        int match(String target){
            if(target.isEmpty())return gateway.isEmpty()?-1:0;
            if(target.equals(gateway))return 33;
            int longest=-1;
            for(String prefix:prefixes){
                String[] parts=prefix.split("/");
                if(parts.length!=2||!parts[1].matches("[0-9]{1,2}"))continue;
                int n=Integer.parseInt(parts[1]);
                if(n>0&&n<=32&&Address.valid(parts[0])&&Address.valid(target)
                    &&(number(parts[0])>>>(32-n))==(number(target)>>>(32-n)))longest=Math.max(longest,n);
            }
            return longest;
        }
        private int number(String ip){
            int v=0;
            for(String field:ip.split("[.]"))v=(v<<8)|Integer.parseInt(field);
            return v;
        }
    }
    static String choose(Collection<Link> links,String target,String preferred,String primary,String hardware){
        String winner="";
        int best=-1;
        for(Link link:links){
            if(Direct.modem(hardware,link.id))continue;
            if(!preferred.isEmpty()){
                if(preferred.equals(link.id))return link.id;
                continue;
            }
            int match=link.match(target);
            if(match<0)continue;
            int score=match*4+(link.id.equals(primary)?2:0)+(link.ethernet?1:0);
            if(score>best){best=score;winner=link.id;}
            else if(score==best)winner="";
        }
        return winner;
    }
}
