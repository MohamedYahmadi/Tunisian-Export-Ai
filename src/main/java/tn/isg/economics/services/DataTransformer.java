package tn.isg.economics.services;

import java.util.Objects;

@FunctionalInterface
public interface DataTransformer<T, R> {

    R transform(T input);

    default <V> DataTransformer<T, V> andThen(DataTransformer<? super R, ? extends V> after) {
        Objects.requireNonNull(after, "after");
        return t -> after.transform(transform(t));
    }
}
