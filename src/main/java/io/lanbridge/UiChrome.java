package io.lanbridge;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.widget.Button;
import android.widget.EditText;

/** Flat shared controls: one surface, no default Material button shadow or nested box. */
final class UiChrome {
 private UiChrome(){}
 static final int SOFT=0xFFEAF0F7,SELECTED=0xFFDCE8FF;
 static int dp(Context c,int n){return Math.round(n*c.getResources().getDisplayMetrics().density);}
 private static GradientDrawable shape(Context c,int fill,int radius){
  GradientDrawable d=new GradientDrawable();
  d.setColor(fill);d.setCornerRadius(dp(c,radius));return d;
 }
 private static Drawable stateSurface(Context c,int fill,int radius){
  GradientDrawable focus=shape(c,fill,radius);
  focus.setStroke(dp(c,2),0xFF8DA3FF);
  StateListDrawable states=new StateListDrawable();
  states.addState(new int[]{android.R.attr.state_focused},focus);
  states.addState(new int[0],shape(c,fill,radius));return states;
 }
 static Drawable touch(Context c,int fill,int radius){
  return new RippleDrawable(ColorStateList.valueOf(0x24172D59),stateSurface(c,fill,radius),shape(c,Color.WHITE,radius));
 }
 static void button(Button b,int fill,int color,int radius){
  b.setStateListAnimator(null);b.setElevation(0);b.setTranslationZ(0);
  b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(0);b.setMinimumHeight(0);
  b.setBackgroundTintList(null);b.setBackground(touch(b.getContext(),fill,radius));
  int disabled=color==Color.WHITE?0xB3FFFFFF:0xFF8D9AAF;
  b.setTextColor(new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[0]},new int[]{disabled,color}));
 }
 static void input(EditText e,int ink,int muted){
  Context c=e.getContext();e.setTextColor(ink);e.setHintTextColor(muted);
  e.setBackgroundTintList(null);e.setBackground(stateSurface(c,SOFT,10));
  e.setPadding(dp(c,12),dp(c,8),dp(c,12),dp(c,8));e.setMinimumHeight(dp(c,48));
 }
}
