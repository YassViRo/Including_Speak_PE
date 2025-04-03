package com.example.includingspeakpe.api;

import com.example.includingspeakpe.models.LoginRequest;
import com.example.includingspeakpe.models.LoginResponse;
import com.example.includingspeakpe.models.RegistroRequest;
import com.example.includingspeakpe.models.RegistroResponse;
import com.example.includingspeakpe.models.ActualizarUsuarioRequest;
import com.example.includingspeakpe.models.ActualizarUsuarioResponse;
import com.example.includingspeakpe.models.Usuario;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;

public interface ApiService {
    @POST("api/auth")
    Call<LoginResponse> login(@Body LoginRequest loginRequest);

    @POST("api/registro")
    Call<RegistroResponse> registro(@Body RegistroRequest registroRequest);

    @PUT("api/usuario/{id}")
    Call<ActualizarUsuarioResponse> actualizarUsuario(
            @Path("id") int id,
            @Header("Authorization") String token,
            @Body ActualizarUsuarioRequest actualizarRequest
    );

    @GET("api/usuario/{id}")
    Call<Usuario> obtenerUsuario(
            @Path("id") int id,
            @Header("Authorization") String token
    );
}
