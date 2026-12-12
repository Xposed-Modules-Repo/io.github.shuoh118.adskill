package io.github.shuoh118.adskill;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import io.github.libxposed.api.XposedInterface;

/*
 * 通用信息流广告过滤（模型层）。
 *
 * 很多 App 的信息流广告不是独立的 View，也不是 SDK，
 * 而是服务端在列表里混了一条数据，模型上带 isAd / is_ad / isSponsored = true。
 * 这类广告在视图层看起来和普通条目一样，只能从数据层剔除。
 *
 * 这里不依赖具体类名，只做两件事：
 *   1. 对象/列表的类名里整词含 ad（FeedAd、AdItem…）→ 认为是广告
 *   2. 对象里有 boolean 字段 isAd / isSponsored / isPromoted 且为 true → 认为是广告
 *
 * 只在通用模式安装，专项 App 用自己的规则，避免重复处理。
 */
public final class AdModel {

    private static final String[] BOOL_KEYS = {
            "isad", "isadvert", "isadvertisement", "isaditem",
            "issponsored", "ispromoted", "ispromotion", "isadvertised"
    };

    private static final Map<Class<?>, Field[]> BOOL_FIELDS = new ConcurrentHashMap<>();
    private static final Map<Class<?>, Field[]> LIST_FIELDS = new ConcurrentHashMap<>();

    private AdModel() {
    }

    public static void install(ClassLoader cl) {
        int n = 0;
        n += hookGson(cl);
        n += hookFastjson(cl);
        Xp.log("AdModel methods=" + n);
    }

    // ---------- Gson ----------
    private static int hookGson(ClassLoader cl) {
        int count = 0;
        try {
            Class<?> gson = Class.forName("com.google.gson.Gson", false, cl);
            for (Method m : gson.getDeclaredMethods()) {
                if (!m.getName().equals("fromJson")) {
                    continue;
                }
                Class<?>[] p = m.getParameterTypes();
                if (p.length != 2 || p[0] != String.class) {
                    continue;
                }
                if (p[1] != Class.class && p[1] != Type.class) {
                    continue;
                }
                try {
                    m.setAccessible(true);
                } catch (Throwable ignored) {
                }
                Xp.hook("admodel.gson." + p[1].getSimpleName(), m,
                        SafeHook.view("admodel.gson", new SafeHook.Body() {
                            @Override
                            public Object run(XposedInterface.Chain chain) throws Throwable {
                                Object result = chain.proceed();
                                sanitize(result);
                                return result;
                            }
                        }));
                count++;
            }
        } catch (Throwable t) {
            Xp.debug("AdModel gson fail :: " + t);
        }
        return count;
    }

    // ---------- fastjson ----------
    private static int hookFastjson(ClassLoader cl) {
        int count = 0;
        try {
            Class<?> json = Class.forName("com.alibaba.fastjson.JSON", false, cl);
            for (Method m : json.getDeclaredMethods()) {
                String name = m.getName();
                if (!name.equals("parseArray") && !name.equals("parseObject")) {
                    continue;
                }
                Class<?>[] p = m.getParameterTypes();
                if (p.length != 2 || p[0] != String.class) {
                    continue;
                }
                if (p[1] != Class.class && p[1] != Type.class) {
                    continue;
                }
                try {
                    m.setAccessible(true);
                } catch (Throwable ignored) {
                }
                Xp.hook("admodel.fastjson." + name + "." + p[1].getSimpleName(), m,
                        SafeHook.view("admodel.fastjson", new SafeHook.Body() {
                            @Override
                            public Object run(XposedInterface.Chain chain) throws Throwable {
                                Object result = chain.proceed();
                                sanitize(result);
                                return result;
                            }
                        }));
                count++;
            }
        } catch (Throwable t) {
            Xp.debug("AdModel fastjson fail :: " + t);
        }
        return count;
    }

    // ---------- 清洗 ----------

    static void sanitize(Object root) {
        if (root == null) {
            return;
        }
        try {
            if (root instanceof List) {
                filter((List<?>) root);
                return;
            }
            for (Field f : listFields(root.getClass())) {
                Object value = f.get(root);
                if (value instanceof List) {
                    filter((List<?>) value);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void filter(List<?> list) {
        try {
            int removed = 0;
            Iterator<?> it = list.iterator();
            while (it.hasNext()) {
                if (isAdItem(it.next())) {
                    try {
                        it.remove();
                        removed++;
                    } catch (Throwable ignored) {
                    }
                }
            }
            if (removed > 0) {
                Xp.log("ad model removed=" + removed);
            }
        } catch (Throwable ignored) {
        }
    }

    static boolean isAdItem(Object o) {
        if (o == null) {
            return false;
        }
        if (isAdClassName(o.getClass().getName())) {
            return true;
        }
        for (Field f : boolFields(o.getClass())) {
            try {
                if (f.getBoolean(o)) {
                    return true;
                }
            } catch (Throwable ignored) {
            }
        }
        return false;
    }

    // 类名里整词含 ad / adverts（FeedAd、AdItem、FeedAdvert）
    static boolean isAdClassName(String fqcn) {
        if (fqcn == null || fqcn.isEmpty()) {
            return false;
        }
        int dot = fqcn.lastIndexOf('.');
        String simple = dot >= 0 ? fqcn.substring(dot + 1) : fqcn;
        int inner = simple.indexOf('$');
        if (inner > 0) {
            simple = simple.substring(0, inner);
        }
        return Names.hasAd(Names.words(simple));
    }

    // isAd / is_ad / isSponsored / isPromoted ...
    static boolean isAdFieldName(String name) {
        if (name == null || name.isEmpty()) {
            return false;
        }
        String n = name.replace("_", "").toLowerCase(Locale.ROOT);
        for (String k : BOOL_KEYS) {
            if (n.equals(k)) {
                return true;
            }
        }
        return false;
    }

    // ---------- 反射缓存 ----------

    private static Field[] boolFields(Class<?> type) {
        Field[] hit = BOOL_FIELDS.get(type);
        if (hit != null) {
            return hit;
        }
        java.util.ArrayList<Field> out = new java.util.ArrayList<>(4);
        Class<?> c = type;
        int guard = 0;
        while (c != null && c != Object.class && guard++ < 3) {
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) {
                    continue;
                }
                if (f.getType() != boolean.class && f.getType() != Boolean.class) {
                    continue;
                }
                if (!isAdFieldName(f.getName())) {
                    continue;
                }
                try {
                    f.setAccessible(true);
                    out.add(f);
                } catch (Throwable ignored) {
                }
            }
            c = c.getSuperclass();
        }
        Field[] arr = out.toArray(new Field[0]);
        BOOL_FIELDS.put(type, arr);
        return arr;
    }

    private static Field[] listFields(Class<?> type) {
        Field[] hit = LIST_FIELDS.get(type);
        if (hit != null) {
            return hit;
        }
        java.util.ArrayList<Field> out = new java.util.ArrayList<>(4);
        Class<?> c = type;
        int guard = 0;
        while (c != null && c != Object.class && guard++ < 3) {
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) {
                    continue;
                }
                if (f.getType() != List.class) {
                    continue;
                }
                try {
                    f.setAccessible(true);
                    out.add(f);
                } catch (Throwable ignored) {
                }
            }
            c = c.getSuperclass();
        }
        Field[] arr = out.toArray(new Field[0]);
        LIST_FIELDS.put(type, arr);
        return arr;
    }
}
