package io.github.xesam.onion;

import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

/**
 * GPS定位库示例（Java 7兼容版）
 * 核心功能：
 * - 异步定位，每次定位大约需要3秒
 * - 缓存机制，30秒内的缓存直接返回
 * - 可扩展的拦截器机制
 */
public class TinyOnionAsync7GpsExample {

    public static void main(String[] args) {
        // 创建位置缓存
        LocationCache locationCache = new LocationCache();

        // 创建日志拦截器
        TinyOnionAsync7.SyncInterceptor<LocationRequest, LocationResponse> loggingSyncInterceptor = new TinyOnionAsync7.SyncInterceptor<LocationRequest, LocationResponse>() {
            @Override
            public LocationResponse intercept(TinyOnionAsync7.Chain<LocationRequest, LocationResponse> chain) throws Exception {
                LocationRequest request = chain.request();
                System.out.println("→ [Logging] 收到定位请求: " + request);

                // 执行下一个拦截器
                LocationResponse response = chain.proceed(request).get();

                System.out.println("← [Logging] 返回定位结果: " + response);
                return response;
            }
        };

        // 创建缓存拦截器
        TinyOnionAsync7.SyncInterceptor<LocationRequest, LocationResponse> cacheSyncInterceptor = new TinyOnionAsync7.SyncInterceptor<LocationRequest, LocationResponse>() {
            @Override
            public LocationResponse intercept(TinyOnionAsync7.Chain<LocationRequest, LocationResponse> chain) throws Exception {
                LocationRequest request = chain.request();
                System.out.println("→ [Cache] 检查位置缓存");

                // 检查缓存
                LocationResponse cachedResponse = locationCache.getCachedLocation();
                if (cachedResponse != null) {
                    long cacheAge = System.currentTimeMillis() - cachedResponse.getTimestamp();
                    if (cacheAge <= TimeUnit.SECONDS.toMillis(30)) {
                        System.out.println("← [Cache] 使用缓存位置，缓存时长: " + cacheAge + "ms");
                        return cachedResponse;
                    } else {
                        System.out.println("  [Cache] 缓存已过期，缓存时长: " + cacheAge + "ms");
                    }
                } else {
                    System.out.println("  [Cache] 无缓存，执行实时定位");
                }

                // 执行实时定位
                LocationResponse response = chain.proceed(request).get();

                // 更新缓存
                locationCache.setCachedLocation(response);
                System.out.println("  [Cache] 更新位置缓存");

                return response;
            }
        };

        // 创建LocationProvider实例
        LocationProvider locationProvider = new LocationProvider();

        // 创建GPS定位处理器，使用LocationProvider提供定位服务
        TinyOnionAsync7.AsyncProcessor<LocationRequest, LocationResponse> gpsProcessor = new TinyOnionAsync7.AsyncProcessor<LocationRequest, LocationResponse>() {
            @Override
            public Future<LocationResponse> process(LocationRequest request) {
                System.out.println("→ [GPS] 开始实时定位");

                // 使用FutureTask将回调方式转换为异步结果
                FutureTask<LocationResponse> futureTask = new FutureTask<LocationResponse>(new java.util.concurrent.Callable<LocationResponse>() {
                    @Override
                    public LocationResponse call() throws Exception {
                        // 使用CountDownLatch等待定位完成
                        final java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(1);
                        final java.util.concurrent.atomic.AtomicReference<LocationResponse> responseRef = new java.util.concurrent.atomic.AtomicReference<>();
                        final java.util.concurrent.atomic.AtomicReference<Exception> exceptionRef = new java.util.concurrent.atomic.AtomicReference<>();

                        // 调用LocationProvider的getLocation方法，传入回调
                        locationProvider.getLocation(new LocationProvider.OnCallback() {
                            @Override
                            public void onSuccess(double latitude, double longitude, long timestamp) {
                                LocationResponse response = new LocationResponse(latitude, longitude, timestamp);
                                System.out.println("← [GPS] 定位完成: " + response);
                                responseRef.set(response);
                                latch.countDown();
                            }

                            @Override
                            public void onFail() {
                                exceptionRef.set(new RuntimeException("GPS定位失败"));
                                latch.countDown();
                            }
                        });

                        // 等待定位完成
                        latch.await();

                        // 检查是否有异常
                        if (exceptionRef.get() != null) {
                            throw exceptionRef.get();
                        }

                        return responseRef.get();
                    }
                });

                // 立即执行异步任务
                new Thread(futureTask).start();

                return futureTask;
            }
        };

        // 构建定位模型
        TinyOnionAsync7<LocationRequest, LocationResponse> locationModel = new TinyOnionAsync7.Builder<LocationRequest, LocationResponse>()
                .addSyncInterceptor(loggingSyncInterceptor)    // 日志拦截器
                .addSyncInterceptor(cacheSyncInterceptor)      // 缓存拦截器
                .processor(gpsProcessor)                // GPS定位处理器
                .build();

        // 创建定位请求
        LocationRequest request = new LocationRequest(LocationRequest.Accuracy.HIGH);

        try {
            System.out.println("=== 第一次定位（同步）===");
            // 第一次定位，无缓存，执行实时定位
            LocationResponse response1 = locationModel.execute(request).get();
            System.out.println("同步定位结果: " + response1);

            System.out.println("\n=== 第二次定位（30秒内，同步）===");
            // 第二次定位，30秒内，使用缓存
            LocationResponse response2 = locationModel.execute(request).get();
            System.out.println("同步定位结果: " + response2);

            System.out.println("\n=== 等待31秒后第三次定位（同步）===");
            // 等待31秒，让缓存过期
            TimeUnit.SECONDS.sleep(31);

            // 第三次定位，缓存已过期，执行实时定位
            LocationResponse response3 = locationModel.execute(request).get();
            System.out.println("同步定位结果: " + response3);

            System.out.println("\n=== 第四次定位（异步）===");
            // 第四次定位，使用异步方式
            Future<LocationResponse> responseFuture = locationModel.execute(request);
            System.out.println("异步定位请求已发送...");

            System.out.println("主线程继续执行其他任务...");

            // 等待异步定位完成
            LocationResponse response4 = responseFuture.get();
            System.out.println("异步定位结果: " + response4);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 定位请求类
     */
    static class LocationRequest {
        private final Accuracy accuracy;

        public LocationRequest(Accuracy accuracy) {
            this.accuracy = accuracy;
        }

        public Accuracy getAccuracy() {
            return accuracy;
        }

        @Override
        public String toString() {
            return "LocationRequest{accuracy=" + accuracy + "}";
        }

        enum Accuracy {
            HIGH,    // 高精度
            BALANCED, // 平衡精度和功耗
            LOW       // 低功耗
        }
    }

    /**
     * 定位响应类
     */
    static class LocationResponse {
        private final double latitude;  // 纬度
        private final double longitude; // 经度
        private final long timestamp;   // 时间戳

        public LocationResponse(double latitude, double longitude, long timestamp) {
            this.latitude = latitude;
            this.longitude = longitude;
            this.timestamp = timestamp;
        }

        public double getLatitude() {
            return latitude;
        }

        public double getLongitude() {
            return longitude;
        }

        public long getTimestamp() {
            return timestamp;
        }

        @Override
        public String toString() {
            return String.format("LocationResponse{lat=%.6f, lng=%.6f, time=%d}",
                    latitude, longitude, timestamp);
        }
    }

    /**
     * 位置缓存类
     */
    static class LocationCache {
        private LocationResponse cachedLocation;

        /**
         * 获取缓存的位置
         *
         * @return 缓存的位置，或null如果没有缓存
         */
        public synchronized LocationResponse getCachedLocation() {
            return cachedLocation;
        }

        /**
         * 设置缓存的位置
         *
         * @param location 要缓存的位置
         */
        public synchronized void setCachedLocation(LocationResponse location) {
            this.cachedLocation = location;
        }

        /**
         * 清除缓存
         */
        public synchronized void clearCache() {
            this.cachedLocation = null;
        }
    }
}
