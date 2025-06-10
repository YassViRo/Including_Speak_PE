package com.example.includingspeakpe.api;

import com.example.includingspeakpe.models.ApiResponse;
import com.example.includingspeakpe.models.CambiarPasswordRequest;
import com.example.includingspeakpe.models.ComparativaTipoUsuarioResponse;
import com.example.includingspeakpe.models.EnviarCodigoRequest;
import com.example.includingspeakpe.models.ImageUploadResponse;
import com.example.includingspeakpe.models.LoginRequest;
import com.example.includingspeakpe.models.LoginResponse;
import com.example.includingspeakpe.models.RegistroRequest;
import com.example.includingspeakpe.models.RegistroResponse;
import com.example.includingspeakpe.models.ActualizarUsuarioRequest;
import com.example.includingspeakpe.models.ActualizarUsuarioResponse;
import com.example.includingspeakpe.models.ReporteHoraActividadResponse;
import com.example.includingspeakpe.models.ReporteMesTraduccionesResponse;
import com.example.includingspeakpe.models.ReporteTipoTraduccionResponse;
import com.example.includingspeakpe.models.ReporteValoracionesPromedioResponse;
import com.example.includingspeakpe.models.SesionFinRequest;
import com.example.includingspeakpe.models.SesionRequest;
import com.example.includingspeakpe.models.SesionResponse;
import com.example.includingspeakpe.models.SesionesCompletasIncompletasResponse;
import com.example.includingspeakpe.models.TraduccionRequest;
import com.example.includingspeakpe.models.Usuario;
import com.example.includingspeakpe.models.VerificarCodigoRequest;
import com.example.includingspeakpe.models.VerificarCorreoRequest;

import java.util.List;

import okhttp3.MultipartBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ApiService {

    //USUARIO
    @POST("/auth")
    Call<LoginResponse> login(@Body LoginRequest loginRequest);

    @POST("/api_registro")
    Call<RegistroResponse> registro(@Body RegistroRequest registroRequest);

    @POST("/api_verificar_correo")
    Call<ApiResponse> verificarCorreo(@Body VerificarCorreoRequest request);


    @PUT("/api_actualizar_usuario/{id}")
    Call<ActualizarUsuarioResponse> actualizarUsuario(
            @Path("id") int id,
            @Header("Authorization") String token,
            @Body ActualizarUsuarioRequest actualizarRequest
    );

    @GET("/api_obtener_usuario/{id}")
    Call<Usuario> obtenerUsuario(
            @Path("id") int id,
            @Header("Authorization") String token
    );

    @Multipart
    @POST("/api_upload_image")
    Call<ImageUploadResponse> uploadImage(
            @Header("Authorization") String token,
            @Part MultipartBody.Part image
    );

    @POST("/api_enviar_codigo_registro")
    Call<ApiResponse> enviarCodigoRegistro(@Body EnviarCodigoRequest request);

    @POST("/api_verificar_codigo")
    Call<ApiResponse> verificarCodigo(@Body VerificarCodigoRequest request);

    @POST("/api_recuperar_password")
    Call<ApiResponse> cambiarPassword(@Body CambiarPasswordRequest request);


    //SESIÓN
    @POST("api_sesion")
    Call<SesionResponse> crearSesion(
            @Header("Authorization") String token,
            @Body SesionRequest sesionRequest
    );

    @PUT("/api_sesion/{id_sesion}/fin")
    Call<ApiResponse> finalizarSesion(
            @Path("id_sesion") int idSesion,
            @Header("Authorization") String token,
            @Body SesionFinRequest finRequest
    );


    //TRADUCCIÓN
    @POST("/api_traduccion")
    Call<ApiResponse> crearTraduccion(
            @Header("Authorization") String token,
            @Body TraduccionRequest request
    );

    //REPORTE 1
    @GET("/api_reporte_tipo_traduccion")
    Call<List<ReporteTipoTraduccionResponse>> getReporteTipoTraduccion(
            @Header("Authorization") String token,
            @Query("anio") int anio,
            @Query("mes") int mes
    );


    //REPORTE 2
    @GET("/api_reporte_traducciones_por_mes")
    Call<List<ReporteMesTraduccionesResponse>> getReporteTraduccionesPorMes(
            @Header("Authorization") String token
    );

    //REPORTE 3
    @GET("/api_reporte_top_horas")
    Call<List<ReporteHoraActividadResponse>> getReporteTopHoras(
            @Header("Authorization") String token,
            @Query("anio") int anio,
            @Query("mes") int mes
    );

    //REPORTE 4
    @GET("api_reporte_valoraciones_promedio")
    Call<ReporteValoracionesPromedioResponse> getReporteValoracionesPromedio(
            @Header("Authorization") String token,
            @Query("anio") int anio,
            @Query("mes") int mes
    );

    //REPORTE 5
    @GET("/api_comparativa_tipo_usuario")
    Call<List<ComparativaTipoUsuarioResponse>> getComparativaTipoUsuario(
            @Header("Authorization") String token,
            @Query("anio") int anio,
            @Query("mes") int mes
    );

    //REPORTE 6
    @GET("api_sesiones_completas_incompletas")
    Call<SesionesCompletasIncompletasResponse> getSesionesCompletasIncompletas(
            @Header("Authorization") String token,
            @Query("anio") int anio,
            @Query("mes") int mes
    );

}
