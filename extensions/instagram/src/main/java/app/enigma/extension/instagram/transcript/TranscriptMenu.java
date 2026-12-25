package app.enigma.extension.instagram.transcript;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.res.Resources;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import java.lang.reflect.Method;
import java.util.ArrayList;

@SuppressWarnings("unused")
public final class TranscriptMenu {
    private static final String TAG = "EnigmaTranscript";
    private static final String ICON = "instagram_closed_captions_enabled_outline_24";
    private static final String OPTION_NAME = "ENIGMA_TRANSCRIPT";
    private static final int OPTION_ORDINAL = 610;

    private static Object feedOption;

    private TranscriptMenu() {
    }

    public static void addReelOption(Context context, Object menu, Object media, Object clipsState) {
        try {
            Object current = InstagramBridge.currentMedia(media, InstagramBridge.carouselIndex(clipsState));
            if (!InstagramBridge.isVideo(current)) return;
            View.OnClickListener onClick = view -> open(context, current);
            Method method = menu.getClass().getDeclaredMethod(InstagramBridge.reelOptionMethodName(),
                    Context.class, View.OnClickListener.class, String.class, int.class);
            method.setAccessible(true);
            method.invoke(menu, context, onClick, Texts.TITLE.get(), icon(context));
        } catch (Exception | LinkageError e) {
            Log.e(TAG, "Could not add the reel option", e);
        }
    }

    public static void addFeedOption(Object creator, Object model, ArrayList<Object> options) {
        try {
            Class<?> styleClass = InstagramBridge.feedOptionStyleClass();
            Object style = null;
            for (Object constant : styleClass.getEnumConstants()) {
                if ("NORMAL".equals(((Enum<?>) constant).name())) style = constant;
            }
            Object option = feedOption();
            Method method = creator.getClass().getDeclaredMethod(InstagramBridge.feedOptionMethodName(),
                    styleClass, option.getClass(), creator.getClass(), model.getClass(),
                    CharSequence.class, ArrayList.class, boolean.class);
            method.setAccessible(true);
            method.invoke(null, style, option, creator, model, Texts.TITLE.get(), options, false);
        } catch (Exception | LinkageError e) {
            Log.e(TAG, "Could not add the feed option", e);
        }
    }

    public static boolean onFeedOption(Object option, Context context, Object media, int index) {
        if (option == null || option != feedOption) return false;
        try {
            Object current = InstagramBridge.currentMedia(media, index);
            if (InstagramBridge.isVideo(current)) open(context, current);
            else Toast.makeText(context, Texts.NOT_VIDEO.get(), Toast.LENGTH_SHORT).show();
        } catch (Exception | LinkageError e) {
            Log.e(TAG, "Could not open the transcript", e);
        }
        return true;
    }

    private static synchronized Object feedOption() throws ReflectiveOperationException {
        if (feedOption == null) {
            Context context = (Context) Class.forName("android.app.ActivityThread")
                    .getMethod("currentApplication").invoke(null);
            feedOption = InstagramBridge.createFeedOption(OPTION_NAME, OPTION_ORDINAL, icon(context));
        }
        return feedOption;
    }

    private static int icon(Context context) {
        Resources resources = context.getResources();
        String resourcePackage = resources.getResourcePackageName(context.getApplicationInfo().icon);
        int id = resources.getIdentifier(ICON, "drawable", resourcePackage);
        return id != 0 ? id : android.R.drawable.ic_menu_edit;
    }

    private static void open(Context context, Object media) {
        Activity activity = activity(context);
        if (activity == null || activity.isFinishing()) return;
        activity.getWindow().getDecorView().post(() -> {
            if (!activity.isFinishing() && !activity.isDestroyed()) TranscriptDialog.show(activity, media);
        });
    }

    private static Activity activity(Context context) {
        while (context instanceof ContextWrapper) {
            if (context instanceof Activity) return (Activity) context;
            context = ((ContextWrapper) context).getBaseContext();
        }
        return null;
    }
}
