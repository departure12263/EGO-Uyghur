package top.dana.voice;

import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.widget.RemoteViews;

/** A private activity alias makes a real widget tap distinct from arbitrary launcher extras. */
public final class TalkWidget extends AppWidgetProvider {
    public void onUpdate(Context c,AppWidgetManager manager,int[] ids){
        Intent launch=new Intent().setClassName(c,c.getPackageName()+".Talk")
            .setAction("top.dana.voice.LISTEN").addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent action=PendingIntent.getActivity(c,58,launch,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        for(int id:ids){
            RemoteViews rv=new RemoteViews(c.getPackageName(),R.layout.talk_widget);
            rv.setOnClickPendingIntent(R.id.talk,action);
            manager.updateAppWidget(id,rv);
        }
    }
}
