package ar.pasturometro.productores;
import android.content.*;import android.database.*;import android.net.Uri;import android.os.ParcelFileDescriptor;import android.provider.OpenableColumns;import java.io.*;
public class ReportProvider extends ContentProvider {
 public boolean onCreate(){return true;}
 private File file(Uri u){String p=u.getPath();if(!"/informe.csv".equals(p)&&!"/actualizacion.apk".equals(p))throw new IllegalArgumentException("Archivo desconocido");return new File(getContext().getCacheDir(),p.substring(1));}
 public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{if(!"r".equals(mode))throw new SecurityException();return ParcelFileDescriptor.open(file(u),ParcelFileDescriptor.MODE_READ_ONLY);}
 public String getType(Uri u){return "/actualizacion.apk".equals(u.getPath())?"application/vnd.android.package-archive":"text/csv";}
 public Cursor query(Uri u,String[] p,String s,String[] a,String o){File f=file(u);MatrixCursor c=new MatrixCursor(new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE});c.addRow(new Object[]{"/actualizacion.apk".equals(u.getPath())?"Pasturometro-Actualizacion.apk":"Informe-Pasturometro.csv",f.length()});return c;}
 public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
 public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
 public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
}
