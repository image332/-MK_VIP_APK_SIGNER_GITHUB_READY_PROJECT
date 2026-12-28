package com.mkvip.apksigner;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.Color;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.security.*;
import java.security.cert.Certificate;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import com.android.apksig.ApkSigner;

public class MainActivity extends Activity {
    private static final int PICK_APK=10, PICK_KEY=11, CREATE_OUT=12;
    private Uri apkUri, keyUri;
    private EditText alias, storePass, keyPass;
    private TextView apkName, keyName, status;
    private Button signButton;
    private ExecutorService worker=Executors.newSingleThreadExecutor();
    private File tempApk, tempKey;
    private String outputName="MK_VIP_SIGNED.apk";

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.rgb(8,10,20));
        getWindow().setNavigationBarColor(Color.rgb(8,10,20));
        buildUi();
    }
    private int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    private TextView text(String s,int size,int color){
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); return t;
    }
    private void buildUi(){
        LinearLayout page=new LinearLayout(this); page.setOrientation(1);
        page.setPadding(dp(20),dp(24),dp(20),dp(20)); page.setBackgroundColor(Color.rgb(8,10,20));
        ScrollView scroll=new ScrollView(this); scroll.addView(page);
        TextView brand=text("MK VIP",25,Color.WHITE); brand.setTypeface(null,1); page.addView(brand);
        TextView sub=text("APK SIGNER  /  LOCAL BUILD TOOL",11,0xff55d9ff); page.addView(sub);
        TextView heading=text("Sign your APK",27,Color.WHITE); heading.setTypeface(null,1);
        LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2); hp.topMargin=dp(30); page.addView(heading,hp);
        TextView desc=text("Select your APK and signing keystore. The signed file is created on this device.",14,0xffaab4cc);
        LinearLayout.LayoutParams dp1=new LinearLayout.LayoutParams(-1,-2); dp1.topMargin=dp(8); page.addView(desc,dp1);
        apkName=text("No APK selected",14,0xffc7d0e5); keyName=text("No keystore selected",14,0xffc7d0e5);
        addPicker(page,"1  SELECT APK","Choose an APK file",apkName,()->pick(PICK_APK));
        addPicker(page,"2  SELECT SIGNING KEY","Choose a .jks or .keystore file",keyName,()->pick(PICK_KEY));
        alias=field(page,"Key alias");
        storePass=field(page,"Keystore password"); storePass.setInputType(129);
        keyPass=field(page,"Key password"); keyPass.setInputType(129);
        signButton=button("SIGN APK  →"); signButton.setOnClickListener(v->startSign());
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(54)); bp.topMargin=dp(22); page.addView(signButton,bp);
        status=text("READY  •  Files remain on this device",12,0xff7f8ba8);
        LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2); sp.topMargin=dp(18); page.addView(status,sp);
        TextView foot=text("Use only APKs and signing keys you own or are authorized to manage.",11,0xff74809b);
        LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(-1,-2); fp.topMargin=dp(30); page.addView(foot,fp);
        setContentView(scroll);
    }
    private void addPicker(LinearLayout p,String title,String hint,TextView value,Runnable action){
        LinearLayout card=new LinearLayout(this); card.setOrientation(1); card.setPadding(dp(14),dp(13),dp(14),dp(13));
        card.setBackgroundColor(0xff151b2d);
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2); cp.topMargin=dp(18); p.addView(card,cp);
        TextView h=text(title,12,0xff55d9ff); h.setTypeface(null,1); card.addView(h);
        Button b=button(hint); b.setOnClickListener(v->action.run()); card.addView(b);
        card.addView(value);
    }
    private EditText field(LinearLayout p,String hint){
        EditText e=new EditText(this); e.setSingleLine(true); e.setTextColor(Color.WHITE);
        e.setHintTextColor(0xff77839e); e.setHint(hint); e.setPadding(dp(12),0,dp(12),0);
        e.setBackgroundColor(0xff151b2d);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(50)); lp.topMargin=dp(12); p.addView(e,lp); return e;
    }
    private Button button(String s){
        Button b=new Button(this); b.setText(s); b.setTextColor(Color.WHITE);
        b.setAllCaps(false); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff176a91)); return b;
    }
    private void pick(int code){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.setType("*/*"); i.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(i,code);
    }
    @Override protected void onActivityResult(int r,int c,Intent d){
        super.onActivityResult(r,c,d); if(c!=RESULT_OK||d==null)return;
        if(r==PICK_APK){apkUri=d.getData(); apkName.setText(apkUri.getLastPathSegment());}
        if(r==PICK_KEY){keyUri=d.getData(); keyName.setText(keyUri.getLastPathSegment());}
        if(r==CREATE_OUT){ signTo(d.getData()); }
    }
    private void startSign(){
        if(apkUri==null||keyUri==null||alias.getText().length()==0||storePass.getText().length()==0){
            status.setText("Select APK, keystore, alias and password first."); return;
        }
        Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT); i.setType("application/vnd.android.package-archive");
        i.addCategory(Intent.CATEGORY_OPENABLE); i.putExtra(Intent.EXTRA_TITLE,outputName); startActivityForResult(i,CREATE_OUT);
    }
    private void signTo(Uri out){
        signButton.setEnabled(false); status.setText("SIGNING  •  Please wait...");
        worker.execute(()->{
            try{
                tempApk=copyToCache(apkUri,"source.apk"); tempKey=copyToCache(keyUri,"signing.keystore");
                KeyStore ks=KeyStore.getInstance("JKS");
                try(InputStream in=new FileInputStream(tempKey)){ks.load(in,storePass.getText().toString().toCharArray());}
                String a=alias.getText().toString();
                Key key=ks.getKey(a, (keyPass.length()==0?storePass.getText():keyPass.getText()).toString().toCharArray());
                if(!(key instanceof PrivateKey))throw new Exception("Alias does not contain a private key.");
                Certificate cert=ks.getCertificate(a);
                if(cert==null)throw new Exception("Certificate not found for alias.");
                File signed=new File(getCacheDir(),"signed.apk");
                ApkSigner.SignerConfig cfg=new ApkSigner.SignerConfig.Builder(a,(PrivateKey)key,java.util.Collections.singletonList(cert)).build();
                new ApkSigner.Builder(java.util.Collections.singletonList(cfg)).setInputApk(tempApk).setOutputApk(signed)
                    .setV1SigningEnabled(true).setV2SigningEnabled(true).setV3SigningEnabled(true).build().sign();
                try(InputStream in=new FileInputStream(signed); OutputStream os=getContentResolver().openOutputStream(out)){
                    byte[] buf=new byte[8192]; int n; while((n=in.read(buf))>0)os.write(buf,0,n);
                }
                runOnUiThread(()->{status.setText("SUCCESS  •  Signed APK saved."); signButton.setEnabled(true);});
            }catch(Exception e){runOnUiThread(()->{status.setText("FAILED  •  "+e.getMessage()); signButton.setEnabled(true);});}
        });
    }
    private File copyToCache(Uri u,String name)throws Exception{
        File f=new File(getCacheDir(),name);
        try(InputStream in=getContentResolver().openInputStream(u);OutputStream o=new FileOutputStream(f)){
            byte[] b=new byte[8192];int n;while((n=in.read(b))>0)o.write(b,0,n);
        } return f;
    }
    @Override protected void onDestroy(){super.onDestroy();worker.shutdown();}
}