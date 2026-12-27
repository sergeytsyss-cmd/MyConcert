package ru.myconcert.stage;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import java.io.InputStream;

/** Bottom-aligned drawing only. No GIF decoder, network work, layout changes, or frame-sized allocations. */
final class SyncCrossingView extends View {
    private static final int CW=100,CH=103,N=24;
    private static final long ROAD_MS=140,TURN_MS=120,RETURN_MS=280;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Rect src=new Rect();
    private final RectF dst=new RectF();
    private final Path stripePath=new Path();
    private Bitmap walk,poses;
    private Boolean loadedLight;
    private boolean light=true,settled=true,assetError=false,returning=false,suppressed=false;
    private long ticket=-1,roadAt,hideAt=-1,moveAt,moveDuration,lastUpdate,turnAt,returnAt;
    private float from,to,returnFraction;
    private SyncVisualPlan.Phase phase=SyncVisualPlan.Phase.IDLE;
    private boolean started,exitMode;
    private Runnable completion;
    SyncCrossingView(Context c){super(c);setVisibility(GONE);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);setClickable(false);}
    private float dp(float n){return n*getResources().getDisplayMetrics().density;}
    private boolean load(boolean light){
        if(loadedLight!=null&&loadedLight==light)return !assetError;
        if(walk!=null)walk.recycle();if(poses!=null)poses.recycle();walk=poses=null;
        loadedLight=light;assetError=false;
        String suffix=light?"light":"dark";
        try(InputStream a=getContext().getAssets().open("sync/walk_"+suffix+".webp");
            InputStream b=getContext().getAssets().open("sync/pose_"+suffix+".webp")){
            BitmapFactory.Options options=new BitmapFactory.Options();options.inScaled=false;
            walk=BitmapFactory.decodeStream(a,null,options);poses=BitmapFactory.decodeStream(b,null,options);
            if(walk==null||poses==null||walk.getWidth()!=CW*12||walk.getHeight()!=CH*8||
                    poses.getWidth()!=CW*2||poses.getHeight()!=CH*4)throw new IllegalStateException("sync sprites");
            return true;
        }catch(Exception|OutOfMemoryError e){assetError=true;return false;}
    }
    boolean usable(){return !assetError;}
    private float current(long now){return CrossingPlan.interpolate(from,to,now-moveAt,moveDuration);}
    private void aim(float target,long now,boolean fresh){
        if(target<=to)return;
        float here=current(now);long delta=lastUpdate==0?220:now-lastUpdate;
        // Interpolate only up to the latest reported work, never extrapolate.
        from=here;to=target;moveAt=Math.max(now,roadAt+ROAD_MS);lastUpdate=now;
        moveDuration=CrossingPlan.duration(here,target,fresh?220:delta);
    }
    void update(SyncVisualPlan.Snapshot s,boolean light,boolean allowed,boolean exitMode){
        this.light=light;this.exitMode=exitMode;
        if(!allowed||s.phase==SyncVisualPlan.Phase.IDLE){
            ticket=s.ticket;phase=s.phase;started=false;returning=false;suppressed=true;
            finishDrawing();return;
        }
        long now=SystemClock.uptimeMillis();
        boolean live=s.phase==SyncVisualPlan.Phase.PREPARING||s.phase==SyncVisualPlan.Phase.EXCHANGE||s.phase==SyncVisualPlan.Phase.WAITING||s.phase==SyncVisualPlan.Phase.FAILED;
        // A manual command may join an already active automatic batch on stage.
        // Re-enable that same ticket without replaying an already completed hidden exchange.
        boolean fresh=s.ticket!=ticket||suppressed&&(live||s.manual&&phase!=SyncVisualPlan.Phase.COMPLETE);
        suppressed=false;
        if(fresh){
            returning=!settled&&phase==SyncVisualPlan.Phase.FAILED;
            returnFraction=current(now);returnAt=now;
            ticket=s.ticket;roadAt=now;hideAt=-1;moveAt=now;moveDuration=0;lastUpdate=now;from=to=0;settled=false;
            phase=SyncVisualPlan.Phase.PREPARING;started=false;
        }else if(settled)return;
        if(!load(light)){finishDrawing();return;}
        if(s.phase==SyncVisualPlan.Phase.FAILED&&phase!=SyncVisualPlan.Phase.FAILED){
            from=to=current(now);moveAt=now;moveDuration=0;turnAt=now;returning=false;
        }else if(s.phase==SyncVisualPlan.Phase.WAITING){
            // A user decision or a safe-apply boundary is not a successful sync.
            // Keep the last genuine position, without playing a false success.
            if(phase!=SyncVisualPlan.Phase.WAITING){
                from=to=current(now);moveAt=now;moveDuration=0;
            }
        }else if(s.started||s.first&&s.folderReady){
            aim(s.first?s.percent/100f:CrossingPlan.fraction(s.percent),now,fresh);
        }
        phase=s.phase;started=s.started||s.first&&s.folderReady;
        setVisibility(VISIBLE);
        setClickable(phase==SyncVisualPlan.Phase.FAILED);
        setImportantForAccessibility(phase==SyncVisualPlan.Phase.FAILED?IMPORTANT_FOR_ACCESSIBILITY_YES:IMPORTANT_FOR_ACCESSIBILITY_NO);
        setContentDescription(phase==SyncVisualPlan.Phase.FAILED?"Синхронизация не завершена. Настройки синхронизации":null);
        invalidate();
    }
    void afterComplete(Runnable r){
        if(settled||getVisibility()!=VISIBLE){post(r);return;}
        completion=r;
    }
    private void finishDrawing(){
        settled=true;returning=false;setClickable(false);setVisibility(GONE);
        Runnable run=completion;completion=null;if(run!=null)post(run);
    }
    private void sprite(Canvas c,Bitmap bitmap,int i,int f,float x,float h,float floor,boolean reverse){
        if(bitmap==null)return;
        float scale=h/96f,w=CW*scale,ht=CH*scale;
        float left=x-h*.49f;
        dst.set(left,floor-h-2*scale,left+w,floor-h-2*scale+ht);
        int col=bitmap==walk?f%12:f,row=bitmap==walk?i*2+f/12:i;
        src.set(col*CW,row*CH,(col+1)*CW,(row+1)*CH);
        if(reverse){int count=c.save();c.scale(-1,1,dst.centerX(),dst.centerY());c.drawBitmap(bitmap,src,dst,paint);c.restoreToCount(count);}
        else c.drawBitmap(bitmap,src,dst,paint);
    }
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        if(settled||assetError||getWidth()==0)return;
        long now=SystemClock.uptimeMillis();float width=getWidth(),height=getHeight();
        // Scale for small phones and retain a narrow strip on tablets.
        float h=Math.min(dp(58),width/6.6f),stripe=Math.max(2,dp(10));
        float reveal=Math.min(1f,(now-roadAt)/(float)ROAD_MS);
        float fraction=current(now),travel=CrossingPlan.exitDistance(width,h,fraction);
        float origin=CrossingPlan.exitStart(h);
        boolean moving=now-moveAt<moveDuration&&fraction<to;
        if(returning&&now-returnAt>=RETURN_MS){returning=false;moveAt=now;from=0;moveDuration=Math.max(120,moveDuration);fraction=0;travel=0;moving=to>0;}
        if(phase==SyncVisualPlan.Phase.COMPLETE&&fraction>=1&&!returning){
            if(hideAt<0)hideAt=now;
            reveal=Math.max(0,1-(now-hideAt)/(float)ROAD_MS);
            if(reveal<=0){finishDrawing();return;}
        }
        // The bottom of the zebra is exactly the bottom of the app content, not the navigation bar.
        float roadBottom=height+(1-reveal)*stripe,roadTop=roadBottom-stripe;
        paint.setColor(Color.BLACK);
        c.drawRect(0,roadTop,width,roadBottom,paint);
        paint.setColor(Color.WHITE);
        float gap=Math.max(dp(14),h*.30f),stripeW=Math.max(dp(4),gap*.42f);
        float inset=stripe*.13f,slant=CrossingPlan.stripeSlant(stripe);
        // Same opaque black surface in both themes; white stripes lean right at the far edge.
        for(float x=-gap;x<width;x+=gap){
            stripePath.reset();
            stripePath.moveTo(x+slant,roadTop+inset);
            stripePath.lineTo(x+slant+stripeW*.80f,roadTop+inset);
            stripePath.lineTo(x+stripeW,roadBottom-inset);
            stripePath.lineTo(x,roadBottom-inset);
            stripePath.close();c.drawPath(stripePath,paint);
        }
        float floor=height-stripe*.45f;
        if(returning){
            float q=Math.min(1f,(now-returnAt)/(float)RETURN_MS);
            float old=CrossingPlan.errorAnchor(CrossingPlan.exitStart(h)+CrossingPlan.exitDistance(width,h,returnFraction),width,h);
            float x=old+(CrossingPlan.start(h)-old)*q;
            float d=Math.abs(old-x);
            for(int i=0;i<4;i++)sprite(c,walk,i,CrossingPlan.frame(i,d,h),x+i*CrossingPlan.spacing(h),h,floor,true);
        }else if(phase==SyncVisualPlan.Phase.FAILED){
            // If connection failed before a single step, show the error pose visibly, not fictitious progress.
            float x=CrossingPlan.errorAnchor(origin+travel-1.5f*h*(.75f-.64f),width,h);
            int pose=now-turnAt<TURN_MS?0:1;
            for(int i=0;i<4;i++)sprite(c,poses,i,pose,x+i*h*.75f,h,floor,false);
        }else if(reveal>=1&&!(phase==SyncVisualPlan.Phase.COMPLETE&&fraction>=1)){
            float x=origin+travel;
            for(int i=0;i<4;i++)sprite(c,walk,i,CrossingPlan.frame(i,travel,h),x+i*CrossingPlan.spacing(h),h,floor,false);
        }
        boolean animating=returning||moving||reveal<1||hideAt>=0||
                (phase==SyncVisualPlan.Phase.FAILED&&now-turnAt<TURN_MS);
        if(animating)postInvalidateOnAnimation();
    }
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();invalidate();}
}
