package com.omarea.gesture.remote;

import android.os.Build;

import com.omarea.gesture.util.GlobalState;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLEncoder;

public class RemoteAPI {
    private static String host = "http://localhost:8906/";

    public static boolean isOnline() {
        String result = loadContent("version");
        return result != null && !result.isEmpty();
    }

    public static String[] getRecents() {
        String result = loadContent((Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) ? "recent-9" : "recent-10");
        if (result == null || result.isEmpty()) {
            return new String[0];
        }
        return result.split("\n");
    }

    public static int getBarAutoColor(boolean delayScreenCap) {
        // TODO:改为可配置而非自动
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            String isLightColor = loadContent("nav-light-color");
            if (isLightColor != null && isLightColor.equals("true")) {
                return 0xFF000000;
            }
        }
        if (delayScreenCap) {
            // 延缓截图，以免在动画播放期间过早的截图导致颜色取到的还是黑色背景
            try {
                Thread.sleep(300);
            } catch (Exception ignored) {
            }
        }

        String colorStr = loadContent("bar-color?" + GlobalState.displayWidth + "x" + GlobalState.displayHeight);

        if (!(colorStr == null || colorStr.isEmpty())) {
            try {
                return Integer.parseInt(colorStr);
            } catch (Exception ignored) {
            }
        }
        return Integer.MIN_VALUE;
    }

    private static String loadContent(final String api) {
        return loadUrl(host + api);
    }

    /**
     * 同步发起一次网络请求，最多等待 5 秒。
     * 每次调用使用独立的锁对象，避免并发请求之间互相串扰；
     * 用完成标志配合 wait 循环，防止工作线程先完成导致通知丢失而白等超时。
     */
    private static String loadUrl(final String urlString) {
        final Object lock = new Object();
        final boolean[] completed = {false};
        final String[] result = {null};
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    URL url = new URL(urlString);
                    result[0] = readResponse(url.openConnection());
                } catch (Exception ignored) {
                } finally {
                    synchronized (lock) {
                        completed[0] = true;
                        lock.notifyAll();
                    }
                }
            }
        }).start();

        synchronized (lock) {
            long deadline = System.currentTimeMillis() + 5000;
            while (!completed[0]) {
                long remaining = deadline - System.currentTimeMillis();
                if (remaining <= 0) {
                    break;
                }
                try {
                    lock.wait(remaining);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        return result[0];
    }

    public static String getColorPollingApps() {
        String result = loadUrl("https://vtools.oss-cn-beijing.aliyuncs.com/EdgeGesture/color-polling-apps.txt");
        return (result == null || result.isEmpty()) ? null : result;
    }

    private static String readResponse(URLConnection connection) {
        try {
            connection.setConnectTimeout(500);
            connection.setReadTimeout(3000);

            StringBuilder stringBuffer = new StringBuilder();
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
            String line = null;
            while (true) {
                line = bufferedReader.readLine();
                if (line == null) {
                    break;
                } else {
                    stringBuffer.append(line);
                    stringBuffer.append("\n");
                }
            }
            return stringBuffer.toString().trim();
        } catch (IOException ignored) {
        }
        return null;
    }

    public static void fixDelay() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                loadContent("fix-delay");
            }
        }).start();
    }

    public static void xiaomiHandymode(final int mode) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                loadContent("xiaomi-handymode?" + mode);
            }
        }).start();
    }

    public static void startActivity(final String params) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    StringBuilder paramsBuilder = new StringBuilder("am start -n com.omarea.gesture/.AppSwitchActivity");
                    if (params != null) {
                        paramsBuilder.append(" ");
                        paramsBuilder.append(params);
                    }
                    paramsBuilder.append(" --activity-no-animation --activity-no-history --activity-exclude-from-recents --activity-clear-top --activity-clear-task");
                    loadContent("shell?" + URLEncoder.encode(paramsBuilder.toString(), "UTF-8"));
                } catch (Exception ignored) {
                }
            }
        }).start();
    }
}
