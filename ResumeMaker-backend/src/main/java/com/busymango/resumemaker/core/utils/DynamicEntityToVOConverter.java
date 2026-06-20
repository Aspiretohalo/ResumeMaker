package com.busymango.resumemaker.core.utils;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

public final class DynamicEntityToVOConverter {

    /* =========================  类型转换器注册表  ========================= */
    private static final Map<ClassPair, Function<Object, ?>> CONVERTER = new HashMap<>();

    static {
        // String ← 任意基本包装类
        register(Integer.class, String.class, Object::toString);
        register(Long.class,    String.class, Object::toString);
        register(Double.class,  String.class, Object::toString);
        // 可以继续注册：Enum←String、LocalDateTime←String 等
    }

    /* =========================  对外 API  ========================= */
    public static <T, V> V convert(T entity, Class<V> voClass) {
        try {
            V vo = voClass.getDeclaredConstructor().newInstance();

            Map<String, Field> voFieldMap = new HashMap<>();
            for (Field f : voClass.getDeclaredFields()) {
                voFieldMap.put(f.getName(), f);
            }

            for (Field ef : entity.getClass().getDeclaredFields()) {
                ef.setAccessible(true);
                Object val = ef.get(entity);
                if (val == null) continue;

                Field vf = voFieldMap.get(ef.getName());
                if (vf == null) continue;

                vf.setAccessible(true);
                Object converted = convertIfNecessary(val, vf.getType());
                vf.set(vo, converted);
            }
            return vo;
        } catch (Exception e) {
            throw new RuntimeException("convert error", e);
        }
    }

    /* =========================  内部工具  ========================= */
    private static Object convertIfNecessary(Object value, Class<?> target) {
        Class<?> src = value.getClass();
        if (target.isAssignableFrom(src)) return value;   // 无需转换

        Function<Object, ?> f = CONVERTER.get(new ClassPair(src, target));
        if (f == null)
            throw new IllegalArgumentException(
                    "No converter: " + src.getName() + " -> " + target.getName());
        return f.apply(value);
    }

    private static void register(Class<?> from, Class<?> to, Function<Object, ?> func) {
        CONVERTER.put(new ClassPair(from, to), func);
    }

    /* 不可变键 */
    private static final class ClassPair {
        private final Class<?> from;
        private final Class<?> to;
        ClassPair(Class<?> from, Class<?> to) {
            this.from = from;
            this.to = to;
        }
        @Override public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof ClassPair)) return false;
            ClassPair pair = (ClassPair) o;
            return from.equals(pair.from) && to.equals(pair.to);
        }
        @Override public int hashCode() {
            return 31 * from.hashCode() + to.hashCode();
        }
    }

    /* 工具类禁止实例化 */
    private DynamicEntityToVOConverter() {}
}