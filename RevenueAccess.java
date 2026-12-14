package com.partnerstudio.runtime;

import java.time.OffsetDateTime;
import org.json.JSONObject;
import org.json.JSONArray;

/** One foreground account. Only login and the permission lookup may precede a grant. */
final class RevenueAccess implements SalesClient.Wire {
    static final int VIEW_JOURNEY_FINANCE=47;
    static final String CURRENT="Membership/GetCurrentUser";
    private final SalesClient.Wire transport;
    private final long branch;
    private final SalesClient client;
    private String token;
    private JSONObject device;
    private long user;
    enum Scope { MENU, REVENUE, STATEMENT }
    static final int SALES=1,ACCOUNTING=2;
    private int grants;
    private long partner;
    private Scope active;
    static final class Denied extends Exception {}

    RevenueAccess(SalesClient.Config config,SalesClient.Wire transport){
        this.transport=transport;
        this.branch=id(config.branch);
        client=new SalesClient(config,this);
    }
    private static long id(Object value){
        if(value instanceof Long || value instanceof Integer)return ((Number)value).longValue();
        if(value instanceof String && ((String)value).matches("[0-9]{1,18}"))
            return Long.parseLong((String)value);
        return -1;
    }
    private static boolean success(JSONObject response){
        return response!=null && "Success".equals(response.opt("status"))
            && (!response.has("success") || Boolean.TRUE.equals(response.opt("success")));
    }
    static boolean allows(JSONObject response,long user,long branch,boolean accounting){
        if(user<=0 || branch<=0 || !success(response))return false;
        JSONObject data=response.optJSONObject("data");
        if(data==null || id(data.opt("id"))!=user || !Boolean.TRUE.equals(data.opt("is-active")))return false;
        JSONArray permissions=data.optJSONArray("permissions");
        if(permissions==null)return false;
        boolean found=false;
        for(int i=0;i<permissions.length();i++){
            JSONObject row=permissions.optJSONObject(i);
            if(row==null) return false;
            if(id(row.opt("id"))!=(accounting?167:VIEW_JOURNEY_FINANCE) || id(row.opt("user-id"))!=user ||
                id(row.opt("branch-id"))!=branch)continue;
            if(!(accounting?"MenuItemVisibility":"Journey").equals(row.opt("group")) || !(accounting?"AccountingManagement":"CanViewIncomeExpenseDetail").equals(row.opt("type"))
                || (!row.isNull("is-deleted")&&!Boolean.FALSE.equals(row.opt("is-deleted")))
                || (row.has("is-active")&&!Boolean.TRUE.equals(row.opt("is-active"))))return false;
            found=true;
        }
        return found;
    }
    public JSONObject request(String path,JSONObject body,String auth)throws Exception{
        boolean login="membership/userlogin".equals(path);
        if(login || "client/getsession".equals(path)){
            active=null;grants=0;partner=0;user=0;token=null;device=null;
        }else if(active!=Scope.REVENUE || StatementRequest.PATH.equals(path) || Thread.currentThread().isInterrupted())throw new Denied();
        JSONObject response=transport.request(path,body,auth);
        if(login){
            if(!success(response))throw new Denied();
            JSONObject data=response.getJSONObject("data");
            JSONObject t=data.getJSONObject("token");
            if(!"Success".equals(data.opt("state")) || !"UserLogin".equals(t.opt("type"))
                || branch<=0 || id(data.opt("branch-id"))!=branch)throw new Denied();
            user=id(t.opt("record-id"));
            token=t.opt("data") instanceof String?t.getString("data"):null;
            device=body.getJSONObject("device-session");
            if(user<=0 || token==null || token.trim().isEmpty())throw new Denied();
        }
        return response;
    }
    SalesClient verify(SalesClient.Config config,Scope scope)throws Denied{
        active=null;grants=0;partner=0;
        try{
            if(branch<=0 || branch!=id(config.branch))throw new Denied();
            if(token==null)client.login();
            if(user<=0 || token==null || device==null || Thread.currentThread().isInterrupted())throw new Denied();
            JSONObject body=new JSONObject().put("data",JSONObject.NULL).put("device-session",device)
                .put("token",token).put("date",OffsetDateTime.now().toString()).put("language","tr-TR");
            JSONObject current=transport.request(CURRENT,body,config.mt);
            if(allows(current,user,branch,false))grants|=SALES;
            if(allows(current,user,branch,true)){
                partner=id(current.getJSONObject("data").opt("partner-id"));
                if(partner>0)grants|=ACCOUNTING;
            }
            if(grants==0 || (scope==Scope.STATEMENT&&(grants&ACCOUNTING)==0)
               || (scope==Scope.REVENUE&&(grants&SALES)==0))throw new Denied();
            active=scope;
            return client;
        }catch(Exception failed){throw new Denied();}
    }

    int menu(){return grants;}
    StatementReport statement(StatementRequest range,SalesClient.Config config)throws Exception{
        if(active!=Scope.STATEMENT || (grants&ACCOUNTING)==0 || partner<=0 ||
            id(config.branch)!=branch || Thread.currentThread().isInterrupted())throw new Denied();
        active=null;
        JSONObject body=new JSONObject().put("data",range.payload(partner)).put("device-session",device)
            .put("token",token).put("date",StatementRequest.TIME.format(java.time.ZonedDateTime.now(StatementRequest.TR)))
            .put("language","tr-TR");
        return StatementReport.parse(transport.request(StatementRequest.PATH,body,config.mt),partner);
    }
}
