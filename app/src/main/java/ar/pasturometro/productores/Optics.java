package ar.pasturometro.productores;
import java.util.*;
public final class Optics {
 static final int[] CODES={0x27c8,0x31b6,0x3859,0x569c};
 static final int[][] XY={{1,1},{2,1},{3,1},{2,2},{4,1},{4,2},{4,3},{3,2},{4,4},{3,4},{2,4},{3,3},{1,4},{1,3},{1,2},{2,3}};
 static int[][] pattern(int id){int[][] p=new int[6][6];for(int[] a:p)Arrays.fill(a,1);for(int i=0;i<16;i++)p[XY[i][1]][XY[i][0]]=1-((CODES[id]>>(15-i))&1);return p;}
 static int[][] rotate(int[][] p){int[][] r=new int[6][6];for(int y=0;y<6;y++)for(int x=0;x<6;x++)r[y][x]=p[5-x][y];return r;}
 static int decode(int[][] g){int best=99,id=-1;for(int i=0;i<4;i++){int[][] p=pattern(i);for(int k=0;k<4;k++){int e=0;for(int y=0;y<6;y++)for(int x=0;x<6;x++)if(p[y][x]!=g[y][x])e++;if(e<best){best=e;id=i;}p=rotate(p);}}return best<=1?id:-1;}
 static double[] detect(byte[] data,int w,int h) {
  int n=w*h;int[] hist=new int[256];long total=0;for(int i=0;i<n;i++){int a=data[i]&255;hist[a]++;total+=a;}
  long q=0,s=0;double best=0;int thr=100;for(int t=0;t<256;t++){q+=hist[t];s+=(long)hist[t]*t;if(q>0&&q<n){double d=(double)s/q-(double)(total-s)/(n-q);double score=(double)q*(n-q)*d*d;if(score>best){best=score;thr=t;}}}
  double[] result=new double[4];if(best==0)return result;
  boolean[] seen=new boolean[n];int[] queue=new int[n];
  for(int i=0;i<n;i++){if(seen[i]||(data[i]&255)>thr)continue;int a=0,b=1;queue[0]=i;seen[i]=true;int minx=w,maxx=0,miny=h,maxy=0;int[] ext={Integer.MAX_VALUE,Integer.MIN_VALUE,Integer.MIN_VALUE,Integer.MAX_VALUE};int[][] p=new int[4][2];
   while(a<b){int j=queue[a++],x=j%w,y=j/w;minx=Math.min(x,minx);maxx=Math.max(x,maxx);miny=Math.min(y,miny);maxy=Math.max(y,maxy);int[] z={x+y,x-y,x+y,x-y};for(int k=0;k<4;k++)if((k==0||k==3)?z[k]<ext[k]:z[k]>ext[k]){ext[k]=z[k];p[k][0]=x;p[k][1]=y;}
   int[] neighbours={x>0?j-1:-1,x<w-1?j+1:-1,y>0?j-w:-1,y<h-1?j+w:-1};for(int k:neighbours)if(k>=0&&!seen[k]&&(data[k]&255)<=thr){seen[k]=true;queue[b++]=k;}}
   int bw=maxx-minx+1,bh=maxy-miny+1;if(bw<20||bh<20||bw>Math.min(w,h)*.8||bh>Math.min(w,h)*.8||(double)bw/bh<.55||(double)bw/bh>1.8||b<bw*bh*.20||b>bw*bh*.92||minx<3||miny<3||maxx>w-4||maxy>h-4)continue;
   int[] A=p[0],B=p[1],C=p[2],D=p[3];double dx1=B[0]-C[0],dx2=D[0]-C[0],dx3=A[0]-B[0]+C[0]-D[0],dy1=B[1]-C[1],dy2=D[1]-C[1],dy3=A[1]-B[1]+C[1]-D[1],det=dx1*dy2-dx2*dy1;if(Math.abs(det)<20)continue;double u=(dx3*dy2-dx2*dy3)/det,v=(dx1*dy3-dx3*dy1)/det;int[][] grid=new int[6][6];boolean valid=true;
   for(int y=0;y<6;y++)for(int x=0;x<6;x++){double xx=(x+.5)/6,yy=(y+.5)/6,z=1+u*xx+v*yy;if(Math.abs(z)<1e-5){valid=false;continue;}int X=(int)Math.round((A[0]+(B[0]-A[0]+u*B[0])*xx+(D[0]-A[0]+v*D[0])*yy)/z),Y=(int)Math.round((A[1]+(B[1]-A[1]+u*B[1])*xx+(D[1]-A[1]+v*D[1])*yy)/z);if(X<0||X>=w||Y<0||Y>=h){valid=false;continue;}grid[y][x]=(data[Y*w+X]&255)<=thr?1:0;}
   if(!valid)continue;int id=decode(grid);if(id<0)continue;double area=0;for(int k=0;k<4;k++)area+=(double)p[k][0]*p[(k+1)%4][1]-(double)p[(k+1)%4][0]*p[k][1];double size=Math.sqrt(Math.abs(area)/2);if(size>=18)result[id]=Math.max(result[id],size);
  }return result;
 }
 static int count(double[] v){int n=0;for(double x:v)if(x>0)n++;return n;}
 static double height(double[] tags,double[] zero,double[] second,double mm){double[] r=new double[4];int n=0;for(int i=0;i<4;i++)if(tags[i]>0&&zero[i]>0&&second[i]>zero[i]*1.015)r[n++]=(1/tags[i]-1/zero[i])*mm/(1/second[i]-1/zero[i]);if(n<2)return Double.NaN;Arrays.sort(r,0,n);double m=n%2==0?(r[n/2]+r[n/2-1])/2:r[n/2];if(m< -12||m>600||r[n-1]-r[0]>Math.max(18,Math.abs(m)*.12))return Double.NaN;return Math.max(0,m/10);}
}
