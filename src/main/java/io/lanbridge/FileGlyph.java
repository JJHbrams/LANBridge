package io.lanbridge;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Consistent crisp format marks; no emoji fonts or external icon assets. */
final class FileGlyph extends Drawable {
 private final FileKind.Kind kind;private final String label;
 private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final int intrinsic;
 FileGlyph(FileKind.Kind kind,String name,int dp48){this.kind=kind;this.label=FileKind.label(kind,name);intrinsic=dp48;}
 @Override public int getIntrinsicWidth(){return intrinsic;}
 @Override public int getIntrinsicHeight(){return intrinsic;}
 private int color(){switch(kind){
  case FOLDER:return 0xFFC4862F;case IMAGE:return 0xFF18775F;case VIDEO:return 0xFF6553B4;
  case AUDIO:return 0xFF087C9A;case PDF:return 0xFFBA424B;case DOCUMENT:return 0xFF3865BB;
  case SHEET:return 0xFF24835B;case SLIDES:return 0xFFBE6537;case ARCHIVE:return 0xFF9A7327;
  case APP:return 0xFF437A58;case CODE:return 0xFF6857A8;case TEXT:return 0xFF54718B;default:return 0xFF63768B;
 }}
 private void fill(int c){p.setColor(c);p.setStyle(Paint.Style.FILL);}
 private void stroke(int c,float w){p.setColor(c);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(w);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);}
 private void round(Canvas c,float l,float t,float r,float b,float radius){c.drawRoundRect(l,t,r,b,radius,radius,p);}
 private void line(Canvas c,float x,float y,float xx,float yy){c.drawLine(x,y,xx,yy,p);}
 @Override public void draw(Canvas canvas){
  Rect b=getBounds();float side=Math.min(b.width(),b.height());if(side<=0)return;
  canvas.save();canvas.translate(b.centerX()-side/2,b.centerY()-side/2);canvas.scale(side/48f,side/48f);
  int ink=color();int pale=0xFF000000|((int)(((ink>>16&255)*.14)+255*.86)<<16)|((int)(((ink>>8&255)*.14)+255*.86)<<8)|(int)(((ink&255)*.14)+255*.86);
  fill(pale);round(canvas,2,2,46,46,10);
  if(kind==FileKind.Kind.FOLDER){
   Path f=new Path();f.moveTo(8,14);f.lineTo(19,14);f.lineTo(22,18);f.lineTo(40,18);f.lineTo(40,35);f.quadTo(40,38,37,38);f.lineTo(11,38);f.quadTo(8,38,8,35);f.close();
   fill(0xFFE3AA51);canvas.drawPath(f,p);stroke(ink,1.3f);canvas.drawPath(f,p);
  }else if(kind==FileKind.Kind.IMAGE||kind==FileKind.Kind.VIDEO||kind==FileKind.Kind.AUDIO){
   stroke(ink,2.0f);
   if(kind==FileKind.Kind.IMAGE){round(canvas,9,11,39,37,4);canvas.drawCircle(18,19,3,p);Path m=new Path();m.moveTo(11,33);m.lineTo(20,24);m.lineTo(27,30);m.lineTo(32,25);m.lineTo(38,31);canvas.drawPath(m,p);}
   else if(kind==FileKind.Kind.VIDEO){round(canvas,9,12,39,36,4);Path q=new Path();q.moveTo(21,18);q.lineTo(31,24);q.lineTo(21,30);q.close();fill(ink);canvas.drawPath(q,p);}
   else {Path q=new Path();q.moveTo(19,32);q.lineTo(19,15);q.lineTo(33,12);q.lineTo(33,28);canvas.drawPath(q,p);fill(ink);canvas.drawOval(11,28,19,35,p);canvas.drawOval(25,24,33,31,p);}
  }else{
   Path f=new Path();f.moveTo(12,8);f.lineTo(28,8);f.lineTo(37,17);f.lineTo(37,36);f.quadTo(37,40,33,40);f.lineTo(15,40);f.quadTo(12,40,12,36);f.close();
   fill(Color.WHITE);canvas.drawPath(f,p);stroke(ink,1.5f);canvas.drawPath(f,p);line(canvas,28,8,28,17);line(canvas,28,17,37,17);
   fill(ink);round(canvas,6,25,42,38,3);
   p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));p.setTextSize(label.length()>4?8:9.5f);p.setTextAlign(Paint.Align.CENTER);p.setColor(Color.WHITE);
   Paint.FontMetrics fm=p.getFontMetrics();canvas.drawText(label,24,31.5f-(fm.ascent+fm.descent)/2,p);
  }
  canvas.restore();
 }
 @Override public void setAlpha(int a){p.setAlpha(a);}
 @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
 @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
