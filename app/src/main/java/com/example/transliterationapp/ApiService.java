package com.example.transliterationapp;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;

public interface ApiService {
    @Multipart
    @POST("transliterate_app")
    Call<ApiResponse> uploadImage(
            @Part MultipartBody.Part image,
            @Part("source_lang") RequestBody sourceLang,
            @Part("target_lang") RequestBody targetLang
    );
}