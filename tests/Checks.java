package com.jdebardi.wankit;
public class Checks {
    static int n;
    static void check(boolean ok) {
        if(!ok) throw new AssertionError("Failed check "+(n+1));
        n++;
    }
    public static void main(String[] args) throws Exception {
        for(int flags=0;flags<32;flags++)
            check(ResumePolicy.recover((flags&1)!=0,(flags&2)!=0,(flags&4)!=0,(flags&8)!=0,(flags&16)!=0)==(flags==15));
        check(UsbProfile.summary("+CSQ: 18,99","+QNWINFO: \"FDD LTE\",\"23415\"").equals("4G • CSQ 18/31"));
        check(UsbProfile.summary("+CSQ: 99,99",null).equals("Network unknown • Signal unknown"));
        check(!UsbProfile.summary(null,"private").contains("private"));
        check(Port.parse("WK:port=ttyUSB7\nWK:busy").contains("No commands sent"));
        check(Port.parse("WK:ok\n+CSQ: 19,99\n+QNWINFO: \"FDD LTE\",\"23415\"").equals("AT OK • 4G • CSQ 19/31"));
        check(!Port.parse("private\nWK:driver=option\nWK:node").contains("private"));
        for(String rat:new String[]{"GSM","EDGE","GPRS"})
            check(Port.parse("WK:driver=option\nWK:port=ttyUSB2\nWK:ok\n+CSQ: 12,99\n+QNWINFO: \""+rat+"\"").equals("driver=option • port=ttyUSB2 • AT OK • 2G • CSQ 12/31"));
        String wired=Ethernet.parse("ROOT\nNET eth0 platform:stmmac - 1\nNET eth1 usb:cdc_ether 2c7c:0125 1\nFAMILY 4\ndefault via 10.0.0.1 dev eth0 table eth0 metric 10\ndefault dev eth1 table 101\nFAMILY 6\ndefault dev eth1 metric 50\n");
        check(wired.contains("eth0   Possible onboard Ethernet")&&wired.contains("eth1   Quectel USB modem"));
        check(wired.contains("table eth0 • metric 10")&&wired.contains("table 101 • metric implicit"));
        check(wired.contains("IPv6 • table main • metric 50")&&!wired.contains("10.0.0.1"));
        check(!Ethernet.parse("ROOT\nNET eth0 usb:r8152 0bda:8153 1\n").contains("Quectel"));
        check(Direct.modem(wired,"eth1")&&!Direct.modem(wired,"eth0")&&!Direct.modem(wired,"eth"));
        check(Direct.frame("AT OK • 2G • CSQ 12/31")==Direct.BASE+9);
        check(Direct.frame("AT OK • 4G • CSQ 31/31")==Direct.END-2);
        check(Direct.frame("Port busy")==Direct.BASE+6);
        RouterPath.Link usb=new RouterPath.Link("eth0","192.168.225.1",true);
        RouterPath.Link lan=new RouterPath.Link("eth2","10.100.8.1",true);
        RouterPath.Link wifi=new RouterPath.Link("wlan0","192.168.1.1",false);
        lan.prefixes.add("10.100.8.20/24");
        java.util.List<RouterPath.Link> paths=java.util.Arrays.asList(usb,lan,wifi);
        String hardware="eth0   Quectel USB modem • link up";
        check(RouterPath.choose(paths,"10.100.8.1","","eth0","").equals("eth2"));
        check(RouterPath.choose(paths,"10.100.8.50","","eth0",hardware).equals("eth2"));
        check(RouterPath.choose(paths,"10.100.8.1","eth0","eth0",hardware).isEmpty());
        check(RouterPath.choose(paths,"","eth2","eth0",hardware).equals("eth2"));
        check(RouterPath.choose(paths,"10.100.8.1","eth9","eth0",hardware).isEmpty());
        check(RouterPath.choose(paths,"10.101.8.1","","eth0",hardware).isEmpty());
        check(RouterPath.choose(paths,"10.101.8.1","wlan0","eth0",hardware).equals("wlan0"));
        check(RouterPath.choose(paths,"","","eth0",hardware).equals("eth2"));
        check(RouterPath.choose(paths,"","","wlan0",hardware).equals("wlan0"));
        check(ResumePolicy.restore(true,true,true));
        check(!ResumePolicy.restore(false,true,true));
        check(!ResumePolicy.restore(true,false,true));
        check(!ResumePolicy.restore(true,true,false));
        check(ResumePolicy.slept(3600010,10));
        check(!ResumePolicy.slept(61000,61000));
        check(!ResumePolicy.slept(14999,10000));
        check(ResumePolicy.slept(15000,10000));
        String fixed="192.168.8.1", gw="10.0.1.1";
        check(Address.target(true,fixed,gw).equals(gw));
        check(Address.target(false,fixed,gw).equals(fixed));
        check(Address.target(false,fixed,"").equals(fixed));
        check(Address.target(true,fixed,"").isEmpty());
        for(String bad:new String[]{"","0.0.0.0","127.0.0.1","192.168.1.256","1.1.1","01.2.3.4","1.1.1.1:80","1.1.1.1@evil","224.0.0.1","169.254.169.254"})
            check(!Address.valid(bad));
        check(!Address.matches("",""));
        check(!Address.matches("abc","def"));
        check(Address.matches("abc","abc"));
        check(Auth.crypt("Hello world!",1,"saltstri").equals("$1$saltstri$YMyguxXMBpd2TEZ.vS/3q1"));
        check(Auth.crypt("Hello world!",5,"saltstring").equals("$5$saltstring$5B8vYYiY.CVt1RlTTf8KbXBH3hsxY/GNooZaBBGWEc5"));
        check(Auth.crypt("Hello world!",6,"saltstring").equals("$6$saltstring$svn8UoSVapNtMuq1ukKS4tPQd8iKwSMHWjl/O817G3uBnIFNjnQJuesI68u4OTLiBFdcbYEdFCoEOfaS35inz1"));
        check(Auth.response("Hello world!",1,"saltstri","123456789abcdef","sha256")
            .equals("50be48fb6c68bbfb63b94806c23dafba29e1ec15da99042a2f5c3d55429f8e22"));
        try {Auth.response("test",1,"salt","nonce","unknown");throw new AssertionError();}
        catch(java.security.GeneralSecurityException ok){n++;}
        check(Api.choose(Api.defaults,new boolean[]{false,true,false})==Api.LUCI);
        check(Api.choose(Api.defaults,new boolean[]{false,false,false})==Api.GL);
        check(Api.choose(new Api[]{null,null,Api.OPEN},new boolean[3])==Api.OPEN);
        check(Api.choose(new Api[3],new boolean[3])==null);
        check(!Api.GL.binding("cert","root").equals(Api.LUCI.binding("cert","root")));
        check(!Api.OPEN.binding("cert","reader").equals(Api.LUCI.binding("cert","reader")));
        check(!Api.OPEN.binding("cert","reader").equals(Api.OPEN.binding("cert","root")));
        for(String invalid:new String[]{"//evil","/../rpc","/@evil","http://example.org","/rpc?foo"}){
            try{new Api(true,443,invalid);throw new AssertionError();}catch(IllegalArgumentException expected){n++;}
        }
        check(UsbProfile.candidate(0x2c7c,0x0125,2,255,true,true));
        check(!UsbProfile.candidate(0x2c7c,0x0125,4,255,true,true));
        check(!UsbProfile.candidate(0x2c7c,0x0125,2,10,true,true));
        check(!UsbProfile.candidate(0x2c7c,0x0125,2,255,false,true));
        check(!UsbProfile.candidate(0x2c7c,0x0125,2,255,true,false));
        check(!UsbProfile.candidate(0,0x0125,2,255,true,true));
        check(!UsbProfile.candidate(0x2c7c,1,2,255,true,true));
        System.out.println(n+" checks passed");
    }
}
