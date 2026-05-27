package top.lovepikachu.minilsposedhook;

import android.os.Build;
import android.util.Log;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;

import io.github.libxposed.api.XposedModule;

public class HookEntry extends XposedModule {
    private static final String TAG = "MiniLSPosedHook-HookEntry";


    @Override
    public void onModuleLoaded(@NonNull ModuleLoadedParam param) {

    }

    @Override
    @RequiresApi(Build.VERSION_CODES.Q)
    public void onPackageLoaded(@NonNull PackageLoadedParam param) {
        Log.d(TAG, "已经成功 Hook 应用程序：" + param.getPackageName());

        ClassLoader cl = param.getDefaultClassLoader();

        try {
            Class<?> appClass = cl.loadClass("android.app.Application");
            var onCreate = appClass.getDeclaredMethod("onCreate");
            this.hook(onCreate).intercept(chain -> {
                Object onCreate_result = chain.proceed();

                try {
                    Class<?> jfA = cl.loadClass("com.ijiami.whitebox.Sm4EncryptBox");



                    // decryptFromBase64_CBC(String key, String cipherText, String iv, int mode)
                    var cMethod = jfA.getDeclaredMethod("decryptFromBase64_CBC",
                            String.class,
                            String.class,
                            String.class,
                            int.class
                    );

                    Log.d(TAG, "Hook 成功。");

                    // 处理服务器数据（示例）
                    WsClient.setMessageHandler(text -> {
                        Log.d(TAG, "服务器发来的内容: " + text);

                        if ("ping".equals(text)) {
                            WsClient.send("pong");
                        }
                    });

                    WsClient.connect();

                    this.hook(cMethod).intercept(inner -> {
                        Object result = inner.proceed();

                        // inner.getThisObject();  拿到这个方法

                        Log.d(TAG, "decryptFromBase64_CBC 返回值: " + result);

                        WsClient.send(result.toString());  // 测试发送
                        return result;
                    });


                } catch (ClassNotFoundException e) {
                    Log.e(TAG, "找不到方法。");
                } catch (Throwable t) {
                    Log.e(TAG, "Hook 失败内部错误：", t);
                }


                return onCreate_result;
            });
        } catch (Throwable t) {
            Log.d(TAG, "Hook Application.onCreate 失败", t);
        }

    }

    @Override
    public void onPackageReady(@NonNull PackageReadyParam param) {

    }


}