package android.graphics;
import java.awt.font.*;
public class Paint { public static final int ANTI_ALIAS_FLAG=1; int color=0xff000000; Typeface tf=Typeface.DEFAULT; float size=12; Shader sh;
 static final FontRenderContext F=new FontRenderContext(null,true,true);
 public Paint(){} public Paint(int f){} public void setColor(int c){color=c;} public void setTypeface(Typeface t){tf=t;} public void setTextSize(float s){size=s;} public Shader setShader(Shader s){return sh=s;}
 java.awt.Font font(){return tf.f.deriveFont(size);} public float measureText(String s){return s.isEmpty()?0:(float)font().getStringBounds(s,F).getWidth();}}
