package com.oceanlink.wanprobe;

import java.security.*;
import java.util.Arrays;
import static java.nio.charset.StandardCharsets.UTF_8;

// GL.iNet firmware 4.x uses Unix crypt for the inner challenge calculation.
final class Auth {
    static String hex(byte[] b) {
        StringBuilder result = new StringBuilder();
        for (byte x : b) result.append(Integer.toHexString(256+(x&255)).substring(1));
        return result.toString();
    }

    static String response(String password, int alg, String salt, String nonce, String method)
            throws GeneralSecurityException {
        String hash = method.equalsIgnoreCase("sha256") ? "SHA-256" :
                method.equalsIgnoreCase("md5") ? "MD5" : null;
        if (hash == null || !nonce.matches("[A-Za-z0-9./_+=-]{1,256}"))
            throw new GeneralSecurityException();
        String data = "root:" + crypt(password, alg, salt) + ":" + nonce;
        return hex(MessageDigest.getInstance(hash).digest(data.getBytes(UTF_8)));
    }

    private static byte[] expand(byte[] digest, int size) {
        byte[] out = new byte[size];
        for(int i=0;i<size;i++) out[i] = digest[i%digest.length];
        return out;
    }

    static String crypt(String password, int alg, String salt) throws GeneralSecurityException {
        boolean md5 = alg == 1;
        if ((!md5 && alg != 5 && alg != 6) || !salt.matches("[./A-Za-z0-9]{1,16}")
                || password.isEmpty() || password.length()>256) throw new GeneralSecurityException();
        if (md5 && salt.length()>8) salt = salt.substring(0,8);
        String prefix = "$"+alg+"$";
        MessageDigest d=MessageDigest.getInstance(md5?"MD5":alg==5?"SHA-256":"SHA-512");
        byte[] p=password.getBytes(UTF_8), s=salt.getBytes(UTF_8);
        d.update(p); d.update(s);
        byte[] alt=d.digest(p);
        d.update(p);
        if(md5) d.update(prefix.getBytes(UTF_8));
        d.update(s); d.update(expand(alt,p.length));
        for(int i=p.length;i>0;i>>=1) {
            if(md5) d.update((i&1)==1 ? (byte)0 : p[0]);
            else d.update((i&1)==1 ? alt : p);
        }
        byte[] a=d.digest();
        if(!md5) {
            for(int i=0;i<p.length;i++) d.update(p);
            p=expand(d.digest(),p.length);
            for(int i=0;i<16+(a[0]&255);i++) d.update(s);
            s=expand(d.digest(),s.length);
        }
        for(int i=0;i<(md5?1000:5000);i++) {
            d.update((i&1)==1?p:a);
            if(i%3!=0) d.update(s);
            if(i%7!=0) d.update(p);
            a=d.digest((i&1)==1?a:p);
        }
        Arrays.fill(p,(byte)0);
        StringBuilder out=new StringBuilder(prefix+salt+"$");
        if(md5) {
            for(int i=0;i<5;i++) encode(out,a[i],a[i+6],a[i==4?5:i+12],4);
            encode(out,0,0,a[11],2);
        } else {
            int stride=alg==5?10:21;
            for(int i=0;i<stride;i++) {
                int j=(i*(alg==5?2:1))%3;
                encode(out,a[i+stride*j],a[i+stride*((j+1)%3)],a[i+stride*((j+2)%3)],4);
            }
            if(alg==5) encode(out,0,a[31],a[30],3);
            else encode(out,0,0,a[63],2);
        }
        return out.toString();
    }

    private static void encode(StringBuilder out,int high,int mid,int low,int n) {
        int x=((high&255)<<16)|((mid&255)<<8)|(low&255);
        while(n-->0) {
            out.append("./0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz".charAt(x&63));
            x>>>=6;
        }
    }
}
