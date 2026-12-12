package com.oceanlink.wanprobe;

import android.net.Network;
import java.io.*;
import java.net.*;
import java.security.*;
import java.security.cert.*;
import javax.net.ssl.*;
import org.json.*;
import static java.nio.charset.StandardCharsets.UTF_8;

final class Router {
    private final Network network;
    private final URL endpoint;
    private final String pin;
    private final SSLSocketFactory factory;
    String seen;
    static class Rejected extends IOException {}
    static class Protocol extends IOException {}

    static String fingerprint(X509Certificate cert) throws CertificateException {
        try { return Auth.hex(MessageDigest.getInstance("SHA-256").digest(cert.getEncoded())); }
        catch(NoSuchAlgorithmException e) { throw new CertificateException(e); }
    }

    Router(Network network, String ip, String pin) throws Exception {
        this.network=network;
        this.pin=pin;
        endpoint=new URL("https://"+ip+"/rpc");
        SSLContext tls=SSLContext.getInstance("TLS");
        // An unpinned instance can only request a public challenge. Never install
        // this trust manager as a process default or reuse it after enrolment.
        tls.init(null,new TrustManager[]{new X509TrustManager(){
            public X509Certificate[] getAcceptedIssuers(){return new X509Certificate[0];}
            public void checkClientTrusted(X509Certificate[] chain,String type) throws CertificateException {
                throw new CertificateException();
            }
            public void checkServerTrusted(X509Certificate[] chain,String type) throws CertificateException {
                if(chain==null||chain.length==0) throw new CertificateException();
                if(pin!=null && !pin.equals(fingerprint(chain[0]))) throw new CertificateException();
            }
        }},null);
        factory=tls.getSocketFactory();
    }

    private JSONObject rpc(String method,Object params) throws Exception {
        if(pin==null && !method.equals("challenge")) throw new SecurityException();
        HttpsURLConnection c=(HttpsURLConnection)network.openConnection(endpoint,Proxy.NO_PROXY);
        c.setSSLSocketFactory(factory);
        c.setHostnameVerifier((host,session)->{
            try {return pin==null || pin.equals(fingerprint((X509Certificate)session.getPeerCertificates()[0]));}
            catch(Exception e){return false;}
        });
        c.setConnectTimeout(3500);
        c.setReadTimeout(4000);
        c.setUseCaches(false);
        c.setInstanceFollowRedirects(false);
        c.setRequestMethod("POST");
        c.setRequestProperty("Content-Type","application/json");
        c.setRequestProperty("Connection","close");
        c.setDoOutput(true);
        byte[] request=new JSONObject().put("jsonrpc","2.0").put("id",1)
                .put("method",method).put("params",params).toString().getBytes(UTF_8);
        c.setFixedLengthStreamingMode(request.length);
        try {
            try(OutputStream out=c.getOutputStream()){out.write(request);}
            if(c.getResponseCode()!=200) throw new Protocol();
            seen=fingerprint((X509Certificate)c.getServerCertificates()[0]);
            if(pin!=null && !pin.equals(seen)) throw new SSLException("Changed certificate");
            ByteArrayOutputStream body=new ByteArrayOutputStream();
            try(InputStream in=c.getInputStream()){
                byte[] buf=new byte[4096];
                for(int count;(count=in.read(buf))!=-1;){
                    if(body.size()+count>131072) throw new Protocol();
                    body.write(buf,0,count);
                }
            }
            JSONObject reply=new JSONObject(body.toString("UTF-8"));
            if(!reply.isNull("error")) {
                if(method.equals("challenge")) throw new Protocol();
                throw new Rejected();
            }
            return reply.getJSONObject("result");
        } finally {c.disconnect();}
    }

    JSONObject challenge() throws Exception {
        JSONObject data=rpc("challenge",new JSONObject().put("username","root"));
        if(data.getString("nonce").isEmpty() || data.getString("salt").isEmpty()
                || data.getInt("alg")<1) throw new Protocol();
        return data;
    }

    String login(String password) throws Exception {
        if(pin==null) throw new SecurityException();
        JSONObject data=challenge();
        String hash=Auth.response(password,data.getInt("alg"),data.getString("salt"),
                data.getString("nonce"),data.optString("hash-method","md5"));
        String sid=rpc("login",new JSONObject().put("username","root").put("hash",hash)).getString("sid");
        if(sid.isEmpty()) throw new Rejected();
        return sid;
    }

    void verify(String sid) throws Exception {
        rpc("call",new JSONArray().put(sid).put("system").put("get_info").put(new JSONObject()));
    }
}
