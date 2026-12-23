package android.graphics;
public class Path { public java.awt.geom.GeneralPath p=new java.awt.geom.GeneralPath(); public void reset(){p.reset();} public void moveTo(float x,float y){p.moveTo(x,y);} public void lineTo(float x,float y){p.lineTo(x,y);} public void close(){p.closePath();}}
