package io.github.shuli6b.regionfree.xposed;

import android.util.Log;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import io.github.libxposed.api.XposedInterface;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * Modern Xposed API 101 (libxposed) 与 Legacy Xposed API 82 统一 Hook 桥接层
 */
public final class HookBridge {

    public interface AfterHook {
        Object onAfter(Object thisObj, Object[] args, Object result);
    }

    public interface BeforeArgHook {
        void onBefore(Object thisObj, Object[] args) throws Throwable;
    }

    private final XposedInterface modern;
    private final String pkg;
    private final boolean verbose;

    private HookBridge(XposedInterface modern, String pkg, boolean verbose) {
        this.modern = modern;
        this.pkg = pkg != null ? pkg : "";
        this.verbose = verbose;
    }

    public static HookBridge forModern(XposedInterface xposed, String pkg, boolean verbose) {
        return new HookBridge(xposed, pkg, verbose);
    }

    public static HookBridge forLegacy(String pkg, boolean verbose) {
        return new HookBridge(null, pkg, verbose);
    }

    public boolean isModern() {
        return modern != null;
    }

    public boolean isVerbose() {
        return verbose;
    }

    public void info(String msg) {
        log(Log.INFO, msg);
    }

    public void warn(String msg) {
        log(Log.WARN, msg);
    }

    public void error(String msg) {
        log(Log.ERROR, msg);
    }

    public void debug(String msg) {
        if (!verbose) return;
        log(Log.DEBUG, msg);
    }

    private void log(int priority, String msg) {
        String text = "[" + pkg + "] " + msg;
        try {
            if (modern != null) {
                modern.log(priority, "RegionFree", text);
            } else {
                XposedBridge.log("[RegionFree] " + text);
            }
        } catch (Throwable ignored) {}
    }

    public Class<?> findClass(String className, ClassLoader cl) {
        try {
            return Class.forName(className, false, cl);
        } catch (Throwable ignored) {}
        try {
            return Class.forName(className);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public void hookAllByReturnType(Class<?> cls, String methodName, Class<?> expectedRet, AfterHook hook) {
        if (cls == null) return;
        try {
            for (Method m : cls.getDeclaredMethods()) {
                if (!m.getName().equals(methodName)) continue;
                int mod = m.getModifiers();
                if (Modifier.isAbstract(mod)) continue;
                if (expectedRet != null && !matchesReturn(m.getReturnType(), expectedRet)) continue;
                hookMethodAfter(m, hook);
            }
        } catch (Throwable ignored) {}
    }

    public void hookAllConstByReturnType(Class<?> cls, String methodName, Class<?> expectedRet, final Object value) {
        hookAllByReturnType(cls, methodName, expectedRet, (thisObj, args, res) -> value);
    }

    public void hookAllMethodsAfter(Class<?> cls, String methodName, AfterHook hook) {
        hookAllByReturnType(cls, methodName, null, hook);
    }

    public void hookAllMethodsBefore(Class<?> cls, String methodName, boolean passthroughException, BeforeArgHook hook) {
        if (cls == null) return;
        try {
            for (Method m : cls.getDeclaredMethods()) {
                if (!m.getName().equals(methodName)) continue;
                if (Modifier.isAbstract(m.getModifiers())) continue;
                hookMethodBefore(m, passthroughException, hook);
            }
        } catch (Throwable ignored) {}
    }

    public void hookExactMethodAfter(Class<?> cls, String methodName, Class<?>[] paramTypes, AfterHook hook) {
        Method m = findMethod(cls, methodName, paramTypes);
        if (m != null) hookMethodAfter(m, hook);
    }

    public void hookExactMethodBefore(Class<?> cls, String methodName, Class<?>[] paramTypes,
                                      boolean passthroughException, BeforeArgHook hook) {
        Method m = findMethod(cls, methodName, paramTypes);
        if (m != null) hookMethodBefore(m, passthroughException, hook);
    }

    public void hookAllConstructorsAfter(Class<?> cls, AfterHook hook) {
        if (cls == null) return;
        try {
            for (Constructor<?> ctor : cls.getDeclaredConstructors()) {
                if (modern != null) {
                    modern.hook(ctor).intercept(chain -> {
                        Object res = chain.proceed();
                        try {
                            hook.onAfter(chain.getThisObject(), chain.getArgs().toArray(), res);
                        } catch (Throwable ignored) {}
                        return res;
                    });
                } else {
                    XposedBridge.hookMethod(ctor, new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            try {
                                hook.onAfter(param.thisObject, param.args, param.getResult());
                            } catch (Throwable ignored) {}
                        }
                    });
                }
            }
        } catch (Throwable ignored) {}
    }

    private void hookMethodAfter(Method m, AfterHook hook) {
        try {
            if (modern != null) {
                modern.hook(m).intercept(chain -> {
                    Object res = chain.proceed();
                    try {
                        return hook.onAfter(chain.getThisObject(), chain.getArgs().toArray(), res);
                    } catch (Throwable ignored) {
                        return res;
                    }
                });
            } else {
                XposedBridge.hookMethod(m, new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        try {
                            Object orig = param.getResult();
                            Object next = hook.onAfter(param.thisObject, param.args, orig);
                            if (next != orig) {
                                param.setResult(next);
                            }
                        } catch (Throwable ignored) {}
                    }
                });
            }
        } catch (Throwable ignored) {}
    }

    private void hookMethodBefore(Method m, boolean passthroughException, BeforeArgHook hook) {
        try {
            if (modern != null) {
                XposedInterface.HookBuilder builder = modern.hook(m);
                if (passthroughException) {
                    builder.setExceptionMode(XposedInterface.ExceptionMode.PASSTHROUGH);
                }
                builder.intercept(chain -> {
                    Object[] args = chain.getArgs().toArray();
                    hook.onBefore(chain.getThisObject(), args);
                    return chain.proceed(args);
                });
            } else {
                XposedBridge.hookMethod(m, new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        try {
                            hook.onBefore(param.thisObject, param.args);
                        } catch (Throwable t) {
                            if (passthroughException) {
                                param.setThrowable(t);
                            }
                        }
                    }
                });
            }
        } catch (Throwable ignored) {}
    }

    private static Method findMethod(Class<?> cls, String name, Class<?>[] paramTypes) {
        Class<?> c = cls;
        while (c != null) {
            try {
                Method m = c.getDeclaredMethod(name, paramTypes);
                if (!Modifier.isAbstract(m.getModifiers())) return m;
            } catch (NoSuchMethodException ignored) {}
            c = c.getSuperclass();
        }
        return null;
    }

    private static boolean matchesReturn(Class<?> actual, Class<?> expected) {
        return expected.equals(actual) || expected.isAssignableFrom(actual);
    }
}
