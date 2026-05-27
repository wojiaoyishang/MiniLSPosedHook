package top.lovepikachu.minilsposedhook;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

public final class WsClient {
    private static final String TAG = "MiniLSPosedHook-WS";

    private static final String WS_URL = "ws://127.0.0.1:8765/ws";

    private static OkHttpClient client;
    private static WebSocket webSocket;
    private static MessageHandler messageHandler;

    /*
     * 如果你的 WS 服务端在电脑上：
     *
     *   adb reverse tcp:8765 tcp:8765
     *
     * 然后这里可以写：
     *
     *   ws://127.0.0.1:8765/ws
     *
     * 如果是局域网电脑：
     *
     *   ws://192.168.1.100:8765/ws
     *
     * 如果是公网，建议用：
     *
     *   wss://your-domain.com/ws
     */

    private WsClient() {
    }

    public interface MessageHandler {
        void onMessage(String text);
    }

    public static void setMessageHandler(MessageHandler handler) {
        messageHandler = handler;
    }

    public static synchronized void connect() {
        if (webSocket != null) {
            return;
        }

        client = new OkHttpClient();

        Request request = new Request.Builder()
                .url(WS_URL)
                .build();

        webSocket = client.newWebSocket(request, new WebSocketListener() {
            @Override
            public void onOpen(@NonNull WebSocket ws, @NonNull Response response) {
                Log.d(TAG, "WS 已连接");
            }

            @Override
            public void onMessage(@NonNull WebSocket ws, @NonNull String text) {
                Log.d(TAG, "WS 收到消息: " + text);

                MessageHandler handler = messageHandler;
                if (handler != null) {
                    try {
                        handler.onMessage(text);
                    } catch (Throwable t) {
                        Log.e(TAG, "handler 处理消息失败", t);
                    }
                }
            }

            @Override
            public void onFailure(@NonNull WebSocket ws,
                                  @NonNull Throwable t,
                                  @Nullable Response response) {
                Log.e(TAG, "WS 连接失败", t);
                webSocket = null;
            }

            @Override
            public void onClosed(@NonNull WebSocket ws, int code, @NonNull String reason) {
                Log.d(TAG, "WS 已关闭: " + code + ", " + reason);
                webSocket = null;
            }
        });
    }

    public static void send(String text) {
        if (webSocket == null) {
            Log.e(TAG, "WS 未连接，无法发送");
            return;
        }

        webSocket.send(text);
    }

    public static synchronized void close() {
        if (webSocket != null) {
            webSocket.close(1000, "close");
            webSocket = null;
        }

        if (client != null) {
            client.dispatcher().executorService().shutdown();
            client = null;
        }
    }
}