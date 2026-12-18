package tech.yasintake23.erneyslauncher;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;

final class ElasticSlider extends View {
    interface Listener { void changed(int value); }
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect=new RectF();
    private int min,max,value,accent,track,thumbColor;
    private float stretch=1f,displayed;
    private boolean moving;
    private final boolean reduced;
    private Listener listener;
    private ValueAnimator spring;
    ElasticSlider(Context c,int min,int max,int value,int accent,int track,int thumbColor,boolean reduced){
        super(c);this.min=min;this.max=Math.max(min+1,max);this.value=Math.max(min,Math.min(max,value));this.accent=accent;this.track=track;this.thumbColor=thumbColor;this.reduced=reduced;displayed=fraction();setFocusable(true);setClickable(true);
    }
    void setListener(Listener l){listener=l;}
    float dp(float x){return x*getResources().getDisplayMetrics().density;}
    float fraction(){return (value-min)/(float)(max-min);}
    @Override protected void onDraw(Canvas c){super.onDraw(c);float left=dp(16),right=Math.max(left+1,getWidth()-dp(16)),mid=getHeight()/2f;
        float h=dp(15)*stretch,fill=left+(right-left)*Math.min(1,Math.max(0,displayed));
        paint.setColor(track);rect.set(left,mid-h,right,mid+h);c.drawRoundRect(rect,h,h,paint);
        if(fill>left){paint.setColor(accent);rect.set(left,mid-h,Math.max(left+h,fill),mid+h);c.save();c.clipRect(left,mid-h,fill,mid+h);c.drawRoundRect(rect,h,h,paint);c.restore();}
        paint.setColor(thumbColor);float thumb=dp(10)*(moving?1.12f:1f);c.drawCircle(fill,mid,thumb,paint);
    }
    private void update(int n){n=Math.max(min,Math.min(max,n));if(n!=value){value=n;if(listener!=null)listener.changed(value);}displayed=fraction();invalidate();}
    private void animateStretch(float target){if(spring!=null)spring.cancel();if(reduced){stretch=target;invalidate();return;}spring=ValueAnimator.ofFloat(stretch,target);spring.setDuration(330);spring.setInterpolator(Motion.curve(0,1.35f));spring.addUpdateListener(a->{stretch=(float)a.getAnimatedValue();invalidate();});spring.start();}
    @Override public boolean onTouchEvent(MotionEvent e){
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN: moving=true;getParent().requestDisallowInterceptTouchEvent(true);animateStretch(1.22f);break;
            case MotionEvent.ACTION_MOVE: if(!moving)return false;break;
            case MotionEvent.ACTION_UP: if(!moving)return false;break;
            case MotionEvent.ACTION_CANCEL: moving=false;animateStretch(1f);getParent().requestDisallowInterceptTouchEvent(false);return true;
            default:return super.onTouchEvent(e);
        }
        float x=(e.getX()-dp(16))/Math.max(1,getWidth()-dp(32));update(min+Math.round(x*(max-min)));
        if(e.getActionMasked()==MotionEvent.ACTION_UP){moving=false;getParent().requestDisallowInterceptTouchEvent(false);animateStretch(1f);performClick();}return true;
    }
    @Override public boolean performClick(){super.performClick();return true;}
    @Override public boolean onKeyDown(int key,KeyEvent e){if(key==KeyEvent.KEYCODE_DPAD_LEFT||key==KeyEvent.KEYCODE_DPAD_RIGHT){update(value+(key==KeyEvent.KEYCODE_DPAD_RIGHT?1:-1));return true;}return super.onKeyDown(key,e);}
    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){super.onInitializeAccessibilityNodeInfo(info);info.setClassName("android.widget.SeekBar");info.setRangeInfo(AccessibilityNodeInfo.RangeInfo.obtain(AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_INT,min,max,value));info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS);info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);}
    @Override public boolean performAccessibilityAction(int action,Bundle args){if(action==AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId()&&args!=null){update(Math.round(args.getFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE,value)));return true;}if(action==AccessibilityNodeInfo.ACTION_SCROLL_FORWARD){update(value+1);return true;}if(action==AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD){update(value-1);return true;}return super.performAccessibilityAction(action,args);}
    @Override protected void onDetachedFromWindow(){if(spring!=null)spring.cancel();super.onDetachedFromWindow();}
}
