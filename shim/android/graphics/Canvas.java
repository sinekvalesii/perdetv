package android.graphics;
import java.awt.*; import java.awt.geom.*;
public class Canvas { public Graphics2D g; public Canvas(Graphics2D g){this.g=g;}
 java.util.ArrayDeque<AffineTransform> st=new java.util.ArrayDeque<>(); java.util.ArrayDeque<Shape[]> cl=new java.util.ArrayDeque<>(); public int save(){st.push(g.getTransform());cl.push(new Shape[]{g.getClip()});return 0;} public void restore(){g.setTransform(st.pop());g.setClip(cl.pop()[0]);} public boolean clipRect(float a,float b,float c,float d){g.clip(new Rectangle2D.Float(a,b,c-a,d-b));return true;} public void translate(float a,float b){g.translate(a,b);} public void scale(float a,float b){g.scale(a,b);}
 void p(Paint p){ if(p.sh!=null) g.setPaint(p.sh.p); else g.setColor(new Color(p.color,true)); }
 public void drawRect(float l,float t,float r,float b,Paint p){p(p);g.fill(new Rectangle2D.Float(l,t,r-l,b-t));}
 public void drawRoundRect(RectF q,float x,float y,Paint p){p(p);g.fill(new RoundRectangle2D.Float(q.left,q.top,q.right-q.left,q.bottom-q.top,x*2,y*2));}
 public static java.util.Set<String> seen=new java.util.TreeSet<>(); public void drawPath(Path q,Paint p){p(p);g.fill(q.p);}
 public void drawText(String s,float x,float y,Paint p){p(p);g.setFont(p.font());seen.add(s);g.drawString(s,x,y);}}
