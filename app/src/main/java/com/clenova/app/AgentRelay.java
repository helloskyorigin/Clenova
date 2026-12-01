package com.clenova.app;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.json.*;
import javax.net.ssl.HttpsURLConnection;

/** Optional private HTTPS relay. No Groq API secret in the APK. */
final class AgentRelay {
    static final class Reply {final String text;final int action;Reply(String t,int a){text=t;action=a;}}
    static boolean validEndpoint(String s){
        try{if(s==null||s.length()>2048)return false;URI uri=new URI(s);return "https".equalsIgnoreCase(uri.getScheme())&&uri.getHost()!=null&&uri.getUserInfo()==null&&uri.getFragment()==null&&uri.getQuery()==null&&"/agent".equals(uri.getRawPath())&&(uri.getPort()==-1||uri.getPort()==443);}catch(Exception e){return false;}
    }
    static boolean validToken(String token){return token!=null&&token.matches("[A-Za-z0-9._~+/=\\-]{32,256}");}
    static Reply ask(String endpoint,String token,String prompt,JSONArray context,String language)throws Exception{
        if(Thread.currentThread().isInterrupted()||!validEndpoint(endpoint)||!validToken(token)||!AgentIntelligence.relayTextAllowed(prompt)||context==null||context.length()>3)throw new IOException("Invalid relay configuration");
        for(int i=0;i<context.length();i++)if(!(context.opt(i) instanceof String)||!AgentIntelligence.relayTextAllowed(context.getString(i)))throw new IOException("Invalid context");
        HttpsURLConnection c=(HttpsURLConnection)new URL(endpoint).openConnection();
        try{c.setInstanceFollowRedirects(false);c.setUseCaches(false);c.setRequestMethod("POST");c.setConnectTimeout(10000);c.setReadTimeout(20000);c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");c.setRequestProperty("Authorization","Bearer "+token);
            byte[] request=new JSONObject().put("message",prompt).put("context",context).put("language",AgentReplyLanguage.resolve(language,"en")).toString().getBytes(StandardCharsets.UTF_8);
            c.setFixedLengthStreamingMode(request.length);try(OutputStream out=c.getOutputStream()){out.write(request);}
            if(Thread.currentThread().isInterrupted()||c.getResponseCode()!=200)throw new IOException("Relay unavailable");
            ByteArrayOutputStream data=new ByteArrayOutputStream();try(InputStream in=c.getInputStream()){byte[] buffer=new byte[2048];int n;while((n=in.read(buffer))!=-1){if(Thread.currentThread().isInterrupted())throw new java.io.InterruptedIOException("Request cancelled");if(data.size()+n>16384)throw new IOException("Reply too large");data.write(buffer,0,n);}}
            JSONObject response=new JSONObject(new String(data.toByteArray(),StandardCharsets.UTF_8));String text=response.getString("text").trim();Object raw=response.get("action");if(!(raw instanceof Number)||((Number)raw).doubleValue()!=((Number)raw).intValue())throw new IOException("Invalid action type");int action=((Number)raw).intValue();
            Object schema=response.get("schema");if(!(schema instanceof Number)||((Number)schema).doubleValue()!=1d||!(response.get("mode") instanceof String))throw new IOException("Unsupported relay schema");String mode=response.getString("mode");
            if(!(mode.equals("review")&&action>=0||mode.equals("advice")&&action==-1||mode.equals("clarify")&&action==-1))throw new IOException("Invalid intent mode");
            if(text.isEmpty()||text.length()>1000||action< -1||action>=AgentActions.RELAY_ACTION_COUNT)throw new IOException("Invalid reply");
            return new Reply(text,action);
        }finally{c.disconnect();}
    }
}
