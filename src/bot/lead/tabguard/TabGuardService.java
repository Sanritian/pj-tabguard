package bot.lead.tabguard;

import android.accessibilityservice.AccessibilityService;
import android.graphics.Rect;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class TabGuardService extends AccessibilityService {

    private static final String TARGET_PKG = "com.android.tvsettings";
    private static final String IMAGE_VIEW = "android.widget.ImageView";
    private static final int SIDE_BAR_MAX_X = 300;
    private static final long PULL_COOLDOWN_MS = 400L;

    private long lastPullAt = 0L;

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getEventType() != AccessibilityEvent.TYPE_VIEW_FOCUSED) {
            return;
        }
        CharSequence pkg = event.getPackageName();
        if (pkg == null || !TARGET_PKG.equals(pkg.toString())) {
            return;
        }
        AccessibilityNodeInfo source = event.getSource();
        if (source == null) {
            return;
        }
        Rect focused = new Rect();
        source.getBoundsInScreen(focused);

        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) {
            return;
        }
        List<AccessibilityNodeInfo> tabs = new ArrayList<AccessibilityNodeInfo>();
        collectTabs(root, tabs, 0);

        if (tabs.size() < 3) {
            return;
        }
        Collections.sort(tabs, new Comparator<AccessibilityNodeInfo>() {
            @Override
            public int compare(AccessibilityNodeInfo a, AccessibilityNodeInfo b) {
                Rect ra = new Rect();
                Rect rb = new Rect();
                a.getBoundsInScreen(ra);
                b.getBoundsInScreen(rb);
                if (ra.top != rb.top) {
                    return ra.top < rb.top ? -1 : 1;
                }
                return ra.left < rb.left ? -1 : (ra.left == rb.left ? 0 : 1);
            }
        });

        AccessibilityNodeInfo third = tabs.get(2);
        AccessibilityNodeInfo second = tabs.get(1);
        Rect thirdRect = new Rect();
        third.getBoundsInScreen(thirdRect);

        if (focused.equals(thirdRect)) {
            long now = System.currentTimeMillis();
            if (now - lastPullAt > PULL_COOLDOWN_MS) {
                lastPullAt = now;
                second.performAction(AccessibilityNodeInfo.ACTION_FOCUS);
            }
        }
    }

    private void collectTabs(AccessibilityNodeInfo node, List<AccessibilityNodeInfo> out, int depth) {
        if (node == null || depth > 30) {
            return;
        }
        if (IMAGE_VIEW.equals(node.getClassName())) {
            Rect r = new Rect();
            node.getBoundsInScreen(r);
            if (r.left <= SIDE_BAR_MAX_X && r.width() > 40 && r.height() > 40) {
                out.add(node);
            }
        }
        int count = node.getChildCount();
        for (int i = 0; i < count; i++) {
            collectTabs(node.getChild(i), out, depth + 1);
        }
    }

    @Override
    public void onInterrupt() {
    }
}
