package com.oceanlink.wanprobe;


final class Api {
    static final Api GL=new Api(false,443,"/rpc");
    static final Api LUCI=new Api(true,8443,"/ubus/");
    static final Api OPEN=new Api(true,443,"/ubus/");
    static final Api[] defaults={GL,LUCI,OPEN};
    final boolean ubus;
    final int port;
    final String path;
    Api(boolean ubus,int port,String path){
        if(port<1 || port>65535 || !path.matches("/[A-Za-z0-9_/-]{1,96}") || path.contains("//"))
            throw new IllegalArgumentException();
        this.ubus=ubus;
        this.port=port;
        this.path=path;
    }
    String label(){return (ubus?"OpenWrt ":"GL.iNet ")+port+path;}
    String key(){return label().equals(GL.label())?"":label()+":";}
    String binding(String pin,String user){return key().isEmpty()?pin:key()+user+":"+pin;}
    static String[] labels() {
        return new String[]{"Automatic",GL.label(),LUCI.label(),OPEN.label(),"Custom HTTPS endpoint"};
    }
    static Api choose(Api[] found,boolean[] trusted){
        for(int i=0;i<found.length;i++) if(found[i]!=null && trusted[i]) return found[i];
        for(Api api:found) if(api!=null) return api;
        return null;
    }
}
