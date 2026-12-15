package com.itmecasey.kitted.script;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.function.Function;
import java.util.logging.Logger;

/**
 * Gives ModJS server and startup scripts a global {@code Kitted}. ModJS is optional, so everything goes through
 * reflection; without it nothing is loaded and nothing fails.
 */
public final class ModJsBridge {
    private static final Logger LOG = Logger.getLogger("Kitted");

    private ModJsBridge() {
    }

    /**
     * @param api makes the global for one script type; it is called again each time ModJS reloads that type's scripts
     * @return whether ModJS was there and took the binding
     */
    public static boolean install(Function<String, ?> api) {
        try {
            Class<?> provider = Class.forName("com.itmecasey.modjs.script.BindingProvider");
            Class<?> extra = Class.forName("com.itmecasey.modjs.script.ExtraBindings");
            Class<?> context = Class.forName("org.mozilla.javascript.Context");
            Class<?> scriptable = Class.forName("org.mozilla.javascript.Scriptable");
            Class<?> scriptableObject = Class.forName("org.mozilla.javascript.ScriptableObject");
            Method javaToJs = context.getMethod("javaToJS", Object.class, scriptable);
            Method put = scriptableObject.getMethod("putProperty", scriptable, String.class, Object.class);
            InvocationHandler handler = (proxy, method, args) -> {
                if (method.getName().equals("install") && args != null && args.length == 3) {
                    String type = String.valueOf(args[0]);
                    // Equipment is decided on the server; client scripts get nothing.
                    if (!"CLIENT".equals(type)) {
                        put.invoke(null, args[2], "Kitted", javaToJs.invoke(null, api.apply("modjs_" + type.toLowerCase(java.util.Locale.ROOT)), args[2]));
                    }
                    return null;
                }
                return switch (method.getName()) {
                    case "toString" -> "Kitted binding";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> null;
                };
            };
            Object binding = Proxy.newProxyInstance(provider.getClassLoader(), new Class<?>[] {provider}, handler);
            extra.getMethod("register", provider).invoke(null, binding);
            LOG.info("Kitted: ModJS scripts can use the Kitted global");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LOG.warning("Kitted: could not add the Kitted global to ModJS: " + e);
            return false;
        }
    }
}
