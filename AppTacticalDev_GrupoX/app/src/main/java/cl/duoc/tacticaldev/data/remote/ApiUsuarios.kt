package cl.duoc.tacticaldev.data.remote

import cl.duoc.tacticaldev.data.model.*
import retrofit2.Response
import retrofit2.http.*

/** Endpoints del microservicio ms-usuarios en AWS (puerto 8081). */
interface ApiUsuarios {

    @POST("api/auth/login")
    suspend fun login(@Body req: LoginRequest): Usuario

    @POST("api/auth/registro")
    suspend fun registro(@Body req: UsuarioRequest): Usuario

    @POST("api/auth/recuperar")
    suspend fun recuperar(@Body req: RecuperarPasswordRequest): MensajeResponse

    @PUT("api/usuarios/{id}/perfil")
    suspend fun actualizarPerfil(@Path("id") id: Long, @Body req: PerfilRequest): Usuario

    @PUT("api/usuarios/{id}/password")
    suspend fun cambiarPassword(@Path("id") id: Long, @Body req: CambioPasswordRequest): Response<Unit>

    @GET("api/usuarios")
    suspend fun listar(@Query("rol") rol: Rol? = null): List<Usuario>

    @GET("api/usuarios/{id}")
    suspend fun obtener(@Path("id") id: Long): Usuario

    @POST("api/usuarios")
    suspend fun crear(@Body req: UsuarioRequest): Usuario

    @PUT("api/usuarios/{id}")
    suspend fun actualizar(@Path("id") id: Long, @Body req: UsuarioRequest): Usuario

    @DELETE("api/usuarios/{id}")
    suspend fun eliminar(@Path("id") id: Long): Response<Unit>
}
