package com.example.nutrisnap.service;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;

// Retrofit contract cho API LogMeal dùng để phân tích ảnh món ăn và lấy dinh dưỡng.
public interface LogMealService {
        // Endpoint segmentation nhận ảnh và trả về kết quả nhận diện món theo từng vùng.
    @Multipart
    @POST("v2/image/segmentation/complete")
    Call<ResponseBody> analyzeImage(
            @Header("Authorization") String token,
            @Part MultipartBody.Part image
    );

        // Endpoint này lấy thông tin dinh dưỡng chi tiết từ payload recipe/ingredient đã chuẩn bị.
    @POST("v2/recipe/nutritionalInfo")
    Call<ResponseBody> getNutritionalInfo(
            @Header("Authorization") String token,
            @Body RequestBody body
    );
}
