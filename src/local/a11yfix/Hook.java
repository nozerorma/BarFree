package local.a11yfix;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.util.Log;
import android.view.accessibility.AccessibilityManager;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam;
import java.util.List;

/**
 * Chromium pins the toolbar when any enabled service declares
 * CAPABILITY_CAN_PERFORM_GESTURES (AccessibilityState.isPerformGesturesEnabled).
 * Hooking the getCapabilities() getter can be defeated by ART inlining it into
 * Chromium's compiled code, so we edit the mCapabilities field of the infos returned
 * by AccessibilityManager instead. Those objects are per-call copies in this process,
 * so the system and the services themselves are not affected.
 */
public class Hook implements IXposedHookLoadPackage {
    private static final int GESTURES = AccessibilityServiceInfo.CAPABILITY_CAN_PERFORM_GESTURES;

    private static final XC_MethodHook STRIP = new XC_MethodHook() {
        @Override
        @SuppressWarnings("unchecked")
        protected void afterHookedMethod(MethodHookParam p) {
            List<AccessibilityServiceInfo> list = (List<AccessibilityServiceInfo>) p.getResult();
            if (list == null) return;
            for (AccessibilityServiceInfo info : list) {
                int caps = XposedHelpers.getIntField(info, "mCapabilities");
                if ((caps & GESTURES) != 0) {
                    XposedHelpers.setIntField(info, "mCapabilities", caps & ~GESTURES);
                    Log.w("a11yfix", "cleared gestures bit for " + info.getId() + ": " + caps + " -> " + (caps & ~GESTURES));
                }
            }
        }
    };

    @Override
    public void handleLoadPackage(LoadPackageParam lpp) {
        XposedHelpers.findAndHookMethod(AccessibilityManager.class, "getEnabledAccessibilityServiceList", int.class, STRIP);
        XposedHelpers.findAndHookMethod(AccessibilityManager.class, "getInstalledAccessibilityServiceList", STRIP);
        Log.w("a11yfix", "hooks installed in " + lpp.packageName);
    }
}
