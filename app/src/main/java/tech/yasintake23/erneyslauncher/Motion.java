package tech.yasintake23.erneyslauncher;
import android.animation.TimeInterpolator;
import android.view.View;
import android.view.MotionEvent;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

final class Motion {
    private Motion(){}
    static TimeInterpolator curve(int type, float tension) {
        if(type==1) return new DecelerateInterpolator(1.7f);
        if(type==2) return v -> v*v*(3-2*v);
        return new OvershootInterpolator(tension);
    }
    static void enter(View v, int ms, float distance, int mode, float tension) {
        v.animate().cancel();
        if(ms==0){v.setAlpha(1);v.setTranslationY(0);v.setScaleX(1);v.setScaleY(1);return;}
        v.setTranslationY(distance); v.setAlpha(0);v.setScaleX(.965f);v.setScaleY(.965f);
        v.animate().alpha(1).translationY(0).scaleX(1).scaleY(1).setDuration(ms).setInterpolator(curve(mode,tension)).start();
    }
    static void press(View v, boolean enabled, int duration, float tension) {
        if(!enabled)return;
        v.setOnTouchListener((view,event)->{
            switch(event.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    view.animate().cancel();view.animate().scaleX(.91f).scaleY(.91f).setDuration(Math.min(110,duration)).start();break;
                case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL:
                    view.animate().cancel();view.animate().scaleX(1).scaleY(1).setDuration(duration).setInterpolator(curve(0,tension)).start();break;
            }
            return false;
        });
    }
}
