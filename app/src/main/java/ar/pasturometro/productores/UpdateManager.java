package ar.pasturometro.productores;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.provider.Settings;
import android.os.SystemClock;
import android.widget.Toast;
import java.io.*;
import java.net.*;
import java.security.*;
import java.util.concurrent.*;
import org.json.*;

final class UpdateManager {
 static final String BASE="https://raw.githubusercontent.com/gbraese/pasturometro/descargas-beta/";
 static final long MAX=50L*1024*1024;
 final MainActivity activity;
 final ExecutorService worker=Executors.newSingleThreadExecutor();
 boolean foreground,checking,downloading,prompt,awaitPermission;
 long lastCheck;
 UpdateManager(MainActivity activity){this.activity=activity;}
 int installed(){try{return activity.getPackageManager().getPackageInfo(activity.getPackageName(),0).versionCode;}catch(Exception e){return Integer.MAX_VALUE;}}
 String version(){try{return activity.getPackageManager().getPackageInfo(activity.getPackageName(),0).versionName;}catch(Exception e){return "?";}}
 boolean visible(){return foreground&&!activity.isFinishing()&&!activity.isDestroyed();}
 void pause(){foreground=false;}
 void resume(){foreground=true;if(awaitPermission){awaitPermission=false;if(activity.getPackageManager().canRequestPackageInstalls())install();else toast("Permiso no autorizado. Podés volver a buscar la actualización.");return;}check(false);}
 void toast(String s){Toast.makeText(activity,s,Toast.LENGTH_LONG).show();}
 HttpURLConnection open(String file)throws IOException{
  HttpURLConnection c=(HttpURLConnection)new URL(BASE+file).openConnection();
  c.setConnectTimeout(12000);c.setReadTimeout(20000);c.setUseCaches(false);c.setRequestProperty("Cache-Control","no-cache");c.setInstanceFollowRedirects(false);
  if(c.getResponseCode()!=200){c.disconnect();throw new IOException("Servidor no disponible");}return c;
 }
 byte[] read(String file,int max)throws Exception{
  HttpURLConnection c=open(file);try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){if(out.size()+n>max)throw new IOException("Archivo demasiado grande");out.write(b,0,n);}return out.toByteArray();}finally{c.disconnect();}
 }
 void check(boolean manual){
  if(checking||downloading||prompt||awaitPermission)return;if(!manual&&lastCheck!=0&&SystemClock.elapsedRealtime()-lastCheck<300000)return;
  lastCheck=SystemClock.elapsedRealtime();checking=true;
  worker.execute(()->{try{
   JSONObject j=new JSONObject(new String(read("actualizacion.json",65536),java.nio.charset.StandardCharsets.UTF_8));
   int code=j.getInt("versionCode");String name=j.getString("versionName"),file=j.getString("file"),hash=j.getString("sha256");long size=j.getLong("size");
   if(!file.matches("Pasturometro-Android-[0-9.]+\\.apk")||!hash.matches("[a-fA-F0-9]{64}")||size<=0||size>MAX||name.length()>40)throw new IOException("Metadatos inválidos");
   activity.runOnUiThread(()->{checking=false;if(!visible())return;if(code>installed())offer(j);else if(manual)toast("Ya tenés la última versión instalada.");});
  }catch(Exception e){activity.runOnUiThread(()->{checking=false;if(manual&&visible())toast("No se pudo buscar la actualización. Revisá Internet e intentá de nuevo.");});}});
 }
 void offer(JSONObject j){
  StringBuilder notes=new StringBuilder();JSONArray history=j.optJSONArray("history");if(history!=null)for(int i=0;i<history.length();i++){JSONObject h=history.optJSONObject(i);if(h==null||h.optInt("versionCode")<=installed())continue;notes.append(h.optString("versionName")).append("\n");appendNotes(notes,h.optJSONArray("notes"));}
  if(notes.length()==0)appendNotes(notes,j.optJSONArray("notes"));
  if(notes.length()==0)notes.append("Nueva versión disponible.\n");
  notes.append("\n¿Querés descargar e instalar esta actualización? Se conservarán tus datos de esta versión.");
  prompt=true;AlertDialog dialog=new AlertDialog.Builder(activity).setTitle("Actualización disponible · "+j.optString("versionName")).setMessage(notes.toString()).setNegativeButton("Más tarde",null).setPositiveButton("Descargar", (d,w)->download(j)).create();
  dialog.setOnDismissListener(d->prompt=false);dialog.show();
 }
 void appendNotes(StringBuilder b,JSONArray list){if(list!=null)for(int i=0;i<list.length();i++)b.append("• ").append(list.optString(i)).append("\n");}
 void download(JSONObject j){
  if(downloading)return;downloading=true;
  ProgressDialog p=new ProgressDialog(activity);p.setTitle("Descargando actualización");p.setMessage("Verificando el archivo…");p.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);p.setMax(100);p.setCancelable(false);p.show();
  worker.execute(()->{File temp=new File(activity.getCacheDir(),"actualizacion-pendiente.apk"),apk=new File(activity.getCacheDir(),"actualizacion.apk");try{
   MessageDigest md=MessageDigest.getInstance("SHA-256");long size=j.getLong("size"),total=0;HttpURLConnection c=open(j.getString("file"));
   try(InputStream in=c.getInputStream();FileOutputStream out=new FileOutputStream(temp)){byte[] b=new byte[32768];int n;while((n=in.read(b))!=-1){total+=n;if(total>size||total>MAX)throw new IOException("Tamaño incorrecto");md.update(b,0,n);out.write(b,0,n);int pct=(int)(100*total/size);activity.runOnUiThread(()->p.setProgress(pct));}}finally{c.disconnect();}
   StringBuilder hex=new StringBuilder();for(byte x:md.digest())hex.append(String.format(java.util.Locale.US,"%02x",x&255));
   if(total!=size||!hex.toString().equalsIgnoreCase(j.getString("sha256")))throw new IOException("Verificación incorrecta");
   PackageManager pm=activity.getPackageManager();PackageInfo info=pm.getPackageArchiveInfo(temp.getAbsolutePath(),PackageManager.GET_SIGNATURES);PackageInfo current=pm.getPackageInfo(activity.getPackageName(),PackageManager.GET_SIGNATURES);
   if(info==null||!activity.getPackageName().equals(info.packageName)||info.versionCode!=j.getInt("versionCode")||info.versionCode<=installed()||info.signatures==null||!java.util.Arrays.equals(info.signatures,current.signatures))throw new IOException("Paquete o firma no válidos");
   if(apk.exists()&&!apk.delete())throw new IOException("No se pudo reemplazar");if(!temp.renameTo(apk))throw new IOException("No se pudo guardar");
   activity.runOnUiThread(()->{downloading=false;p.dismiss();if(visible())ready();});
  }catch(Exception ex){temp.delete();activity.runOnUiThread(()->{downloading=false;p.dismiss();if(visible())toast("No se pudo descargar o verificar la actualización. Intentá de nuevo.");});}});
 }
 void ready(){if(activity.getPackageManager().canRequestPackageInstalls()){install();return;}
  new AlertDialog.Builder(activity).setTitle("Permiso para instalar").setMessage("Android requiere autorizar a Pasturómetro para instalar sus actualizaciones verificadas. Podés revocar el permiso después.").setNegativeButton("Cancelar",null).setPositiveButton("Autorizar",(d,w)->{try{awaitPermission=true;activity.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+activity.getPackageName())));}catch(Exception e){awaitPermission=false;toast("No se pudo abrir el permiso de Android.");}}).show();
 }
 void install(){try{Uri uri=Uri.parse("content://"+activity.getPackageName()+".report/actualizacion.apk");Intent i=new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);i.setClipData(ClipData.newRawUri("Actualización",uri));activity.startActivity(i);}catch(Exception e){toast("No se pudo abrir el instalador de Android.");}}
}
