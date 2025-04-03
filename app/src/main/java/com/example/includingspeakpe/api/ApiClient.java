package com.example.includingspeakpe.api;

import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {
    private static final String BASE_URL = "https://yasservirotesis1.pythonanywhere.com/";
    private static ApiService apiService;

    private static OkHttpClient okHttpClient = new OkHttpClient.Builder()
            .addInterceptor(chain -> {
                okhttp3.Request original = chain.request();
                okhttp3.Request request = original.newBuilder()
                        .header("Accept", "application/json")
                        .method(original.method(), original.body())
                        .build();
                return chain.proceed(request);
            })
            .build();

    private static Retrofit getRetrofit() {
        if (apiService == null) {
            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .client(okHttpClient)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
            apiService = retrofit.create(ApiService.class);  // Este es el lugar donde se crea el ApiService
            return retrofit; // Retornamos el objeto retrofit
        }
        return null;  // Esto es innecesario pero lo agregué por si algo falla, como punto de control
    }

    public static ApiService getApiService() {
        if (apiService == null) {
            getRetrofit();
        }
        return apiService;
    }
}
