package io.github.xesam.onion;

public final class LocationProvider {
    public interface OnCallback {
        void onSuccess(double latitude, double longitude, long timestamp);

        void onFail();
    }

    public void getLocation(OnCallback callback) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(3000);
                    double latitude = 39.9042 + (Math.random() - 0.5) * 0.1; // 北京附近
                    double longitude = 116.4074 + (Math.random() - 0.5) * 0.1;
                    callback.onSuccess(latitude, longitude, System.currentTimeMillis());
                } catch (InterruptedException e) {
                    callback.onFail();
                }
            }
        }).start();
    }
}
