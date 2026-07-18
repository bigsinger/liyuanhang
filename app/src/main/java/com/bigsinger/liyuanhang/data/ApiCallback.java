package com.bigsinger.liyuanhang.data;

public interface ApiCallback<T> {
    void onSuccess(T value);
    void onError(String message);
}
