package com.example.crystalplayer;

import android.animation.ValueAnimator;
import android.graphics.Color;
import android.view.View;
import android.view.animation.LinearInterpolator;
import java.util.Calendar;

public class SeasonalBackground {
    private final View view; private ValueAnimator animator; private int[] colors;
    public SeasonalBackground(View view) { this.view=view; setColors(); }
    private void setColors() {
        int m=Calendar.getInstance().get(Calendar.MONTH);
        if(m>=2&&m<=4) colors=new int[]{Color.rgb(24,92,76),Color.rgb(55,145,112),Color.rgb(18,115,98)};
        else if(m>=5&&m<=7) colors=new int[]{Color.rgb(120,74,20),Color.rgb(190,112,30),Color.rgb(120,50,24)};
        else if(m>=8&&m<=10) colors=new int[]{Color.rgb(105,35,48),Color.rgb(160,55,50),Color.rgb(75,35,80)};
        else colors=new int[]{Color.rgb(20,45,85),Color.rgb(35,90,125),Color.rgb(28,55,105)};
    }
    public void start() { animator=ValueAnimator.ofArgb(colors[0],colors[1],colors[2],colors[0]); animator.setDuration(12000); animator.setRepeatCount(ValueAnimator.INFINITE); animator.setInterpolator(new LinearInterpolator()); animator.addUpdateListener(a->view.setBackgroundColor((int)a.getAnimatedValue())); animator.start(); }
    public void stop() { if(animator!=null) animator.cancel(); }
}
