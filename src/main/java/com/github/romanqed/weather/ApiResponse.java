package com.github.romanqed.weather;

public final class ApiResponse<T> {
    private final Class<T> type;
    private final String data;
    private T value;

    public ApiResponse(Class<T> type, String data) {
        this.type = type;
        this.data = data;
    }

    public String data() {
        return this.data;
    }

    public T value() {
        if (this.value != null) {
            return this.value;
        }
        var ret = Util.parseString(this.data, this.type);
        this.value = ret;
        return ret;
    }
}
