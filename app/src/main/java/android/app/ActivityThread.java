package android.app;

import android.content.Context;

/**
 * 编译期 stub：android.app.ActivityThread 是隐藏 API，公开 SDK 不可见。
 * Dhizuku 官方客户端在 init() 里通过它取 Application 兜底；
 * 运行时实际生效的是框架自身的实现，此类永不执行。
 */
public class ActivityThread {
    public static ActivityThread currentActivityThread() {
        throw new UnsupportedOperationException("stub");
    }

    public Context getApplication() {
        throw new UnsupportedOperationException("stub");
    }
}
