package android.graphics;
import java.awt.*; import java.awt.MultipleGradientPaint.CycleMethod;
public class LinearGradient extends Shader {
 public LinearGradient(float a,float b,float c,float d,int[] col,float[] pos,TileMode t){Color[] k=new Color[col.length];for(int i=0;i<k.length;i++)k[i]=new Color(col[i],true);
  p=new LinearGradientPaint(a,b,c,d,pos,k,t==TileMode.REPEAT?CycleMethod.REPEAT:CycleMethod.NO_CYCLE);}
 public LinearGradient(float a,float b,float c,float d,int x,int y,TileMode t){this(a,b,c,d,new int[]{x,y},new float[]{0,1},t);}}
